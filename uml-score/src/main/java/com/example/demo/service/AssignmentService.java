package com.example.demo.service;

import com.example.demo.dto.ScoreResponse;
import com.example.demo.entity.Assignment;
import com.example.demo.entity.Rubric;
import com.example.demo.entity.RubricItem;
import com.example.demo.entity.ScoreRecord;
import com.example.demo.repository.AssignmentRepository;
import com.example.demo.repository.RubricRepository;
import com.example.demo.repository.ScoreRecordRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class AssignmentService {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(AssignmentService.class);

    private final AssignmentRepository assignmentRepository;
    private final RubricRepository rubricRepository;
    private final ScoreRecordRepository scoreRecordRepository;
    private final ModelCapabilityService modelCapabilityService;
    private final ObjectMapper objectMapper;

    public AssignmentService(AssignmentRepository assignmentRepository, RubricRepository rubricRepository, ScoreRecordRepository scoreRecordRepository, ModelCapabilityService modelCapabilityService) {
        this.assignmentRepository = assignmentRepository;
        this.rubricRepository = rubricRepository;
        this.scoreRecordRepository = scoreRecordRepository;
        this.modelCapabilityService = modelCapabilityService;
        this.objectMapper = new ObjectMapper();
    }

    public List<Map<String, Object>> getAllAssignments() {
        List<Assignment> assignments = assignmentRepository.findAll();
        log.info("Found {} assignments", assignments.size());
        if (assignments.isEmpty()) {
            return new ArrayList<>();
        }
        return assignments.stream().map(this::mapAssignmentToDto).collect(Collectors.toList());
    }

    public Map<String, Object> getAssignmentById(Long id) {
        Assignment a = assignmentRepository.findById(id);
        if (a == null) return null;
        return mapAssignmentToDto(a);
    }

    // ... (omitted methods)

    private String normalizeTypeForDb(String type) {
        if (type == null) return "USE_CASE";
        String t = type.toUpperCase();
        if ("USECASE".equals(t)) return "USE_CASE";
        return t;
    }

    private String normalizeTypeForFrontend(String type) {
        if (type == null) return null;
        if ("USE_CASE".equals(type)) return "usecase";
        return type.toLowerCase();
    }

    private String normalizeUsecaseTitleToLegacy(String title) {
        if (title == null) return null;
        String t = title.trim();
        if ("Use Cases（用例）".equals(t)) return "Cases（用例）";
        if ("Actors-Cases Relation（角色用例关系）".equals(t)) return "relationships among actors（角色间关系）";
        if ("Include/Extend Relation（包含/扩展关系）".equals(t)) return "relationships between actors and use cases（角色和用例间关系）";
        return t;
    }

    private Map<String, Object> mapAssignmentToDto(Assignment a) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", a.getId());
        map.put("name", a.getAssignmentName());
        map.put("type", normalizeTypeForFrontend(a.getAssignmentType()));
        map.put("questionText", a.getAssignmentDescription());
        map.put("referenceImage", a.getReferenceImage());
        map.put("createdAt", a.getCreateTime());
        
        // Add submission count
        try {
            int count = scoreRecordRepository.countByAssignmentId(a.getId());
            map.put("submissionCount", count);
        } catch (Exception e) {
            log.error("Error getting submission count for assignment {}: {}", a.getId(), e.getMessage());
            map.put("submissionCount", 0);
        }

        try {
            Rubric r = rubricRepository.findByAssignmentId(a.getId());
            if (r != null) {
                List<RubricItem> items = rubricRepository.findItemsByRubricId(r.getId());
                List<Map<String, Object>> itemDtos = items.stream().map(i -> {
                    Map<String, Object> im = new HashMap<>();
                    im.put("title", normalizeUsecaseTitleToLegacy(i.getItemName()));
                    im.put("suggestion", i.getSuggestedAnswer());
                    im.put("scoring", i.getScoreRule());
                    im.put("maxScore", i.getMaxScore());
                    return im;
                }).collect(Collectors.toList());
                
                map.put("items", itemDtos);
                
                // Reconstruct the rules JSON structure for frontend compatibility
                Map<String, Object> rulesJson = new HashMap<>();
                rulesJson.put("items", itemDtos);
                rulesJson.put("type", normalizeTypeForFrontend(a.getAssignmentType()));
                
                try {
                    map.put("rules", objectMapper.writeValueAsString(rulesJson));
                } catch (JsonProcessingException ex) {
                    map.put("rules", "{}");
                }
            } else {
                map.put("rules", "{}");
                map.put("items", new ArrayList<>());
            }
        } catch (Exception e) {
            log.error("Error getting rubric for assignment {}: {}", a.getId(), e.getMessage());
            map.put("rules", "{}");
            map.put("items", new ArrayList<>());
        }
        return map;
    }

    @Transactional
    public Long createAssignment(Map<String, Object> payload) {
        log.info("Creating assignment with payload: {}", payload);
        String name = (String) payload.get("name");
        String type = (String) payload.get("type");
        String desc = (String) payload.get("questionText");
        String refImg = (String) payload.get("referenceImage");
        
        Assignment a = new Assignment();
        a.setAssignmentName(name);
        a.setAssignmentType(normalizeTypeForDb(type));
        a.setAssignmentDescription(desc);
        a.setReferenceImage(refImg);
        // Ensure createTime is initialized before saving
        a.setCreateTime(java.time.LocalDateTime.now());
        
        Long aid = assignmentRepository.save(a);
        log.info("Saved assignment entity, ID: {}", aid);

        List<Map<String, Object>> items = (List<Map<String, Object>>) payload.get("items");
        if (items != null && !items.isEmpty()) {
            Rubric r = new Rubric();
            r.setAssignmentId(aid);
            r.setTotalScore(100); // Default total
            Long rid = rubricRepository.saveRubric(r);
            log.info("Saved rubric entity, ID: {}", rid);

            for (Map<String, Object> item : items) {
                RubricItem ri = new RubricItem();
                ri.setRubricId(rid);
                ri.setItemName(normalizeUsecaseTitleToLegacy((String) item.get("title")));
                ri.setSuggestedAnswer((String) item.get("suggestion"));
                ri.setScoreRule((String) item.get("scoring"));
                ri.setMaxScore(10); // Default or parse from weight? Frontend sends logic
                rubricRepository.saveRubricItem(ri);
            }
            log.info("Saved {} rubric items", items.size());
        }
        return aid;
    }
    
    @Transactional
    public void updateAssignment(Long id, Map<String, Object> payload) {
        Assignment a = assignmentRepository.findById(id);
        if (a != null) {
            a.setAssignmentName((String) payload.get("name"));
            String type = (String) payload.get("type");
            a.setAssignmentType(normalizeTypeForDb(type));
            a.setAssignmentDescription((String) payload.get("questionText"));
            a.setReferenceImage((String) payload.get("referenceImage"));
            assignmentRepository.update(a);
            
            // Simplified: delete old rubric and re-create
            rubricRepository.deleteRubricByAssignmentId(id);
            
            List<Map<String, Object>> items = (List<Map<String, Object>>) payload.get("items");
            if (items != null && !items.isEmpty()) {
                Rubric r = new Rubric();
                r.setAssignmentId(id);
                r.setTotalScore(100);
                Long rid = rubricRepository.saveRubric(r);

                for (Map<String, Object> item : items) {
                    RubricItem ri = new RubricItem();
                    ri.setRubricId(rid);
                    ri.setItemName(normalizeUsecaseTitleToLegacy((String) item.get("title")));
                    ri.setSuggestedAnswer((String) item.get("suggestion"));
                    ri.setScoreRule((String) item.get("scoring"));
                    ri.setMaxScore(10);
                    rubricRepository.saveRubricItem(ri);
                }
            }
        }
    }

    @Transactional
    public void deleteAssignment(Long id) {
        // Soft delete the assignment
        assignmentRepository.delete(id);
        
        // Note: Even though it's a soft delete, we might want to keep the records for history.
        // If strict cleanup is needed, uncomment below to physically delete associated data:
        // rubricRepository.deleteRubricByAssignmentId(id);
        // scoreRecordRepository.deleteByAssignmentId(id);
    }

    public List<ScoreRecord> getSubmissions(Long assignmentId) {
        return scoreRecordRepository.findByAssignmentId(assignmentId);
    }

    @Transactional
    public Long saveSubmission(Long assignmentId, Map<String, Object> payload) {
        log.info("Saving submission for assignment {}: {}", assignmentId, payload);
        ScoreRecord r = new ScoreRecord();
        r.setAssignmentId(assignmentId);
        
        // Fetch assignment name for redundancy
        Assignment a = assignmentRepository.findById(assignmentId);
        r.setAssignmentName(a != null ? a.getAssignmentName() : "Unknown");
        
        r.setStudentId((String) payload.get("studentNo"));
        r.setStudentName((String) payload.get("studentName"));
        // Ensure totalScore is Integer
        Object scoreObj = payload.get("scoreTotal");
        if (scoreObj instanceof Number) {
            r.setTotalScore(((Number) scoreObj).intValue());
        } else {
            // Handle case where scoreTotal might be null or string
            try {
                r.setTotalScore(Integer.parseInt(String.valueOf(scoreObj)));
            } catch (Exception e) {
                r.setTotalScore(0);
            }
        }
        
        // Extract Model Evaluation Metrics
        String modelName = (String) payload.get("model");
        Integer initialScore = null;
        if (payload.get("initialScore") != null) {
            initialScore = ((Number) payload.get("initialScore")).intValue();
        }
        
        Integer ignoredPoints = 0;
        if (payload.get("ignoredDeductionsPoints") != null) {
            ignoredPoints = ((Number) payload.get("ignoredDeductionsPoints")).intValue();
        }
        
        Boolean hasSupplementary = false;
        if (payload.get("hasSupplementary") != null) {
            hasSupplementary = (Boolean) payload.get("hasSupplementary");
        }
        
        // Calculate and update capability if we have model info
        if (modelName != null && !modelName.isEmpty()) {
            double accuracy = modelCapabilityService.evaluateAndUpdateCapability(modelName, ignoredPoints, hasSupplementary);
            r.setInitialScore(initialScore);
            r.setIgnoredDeductionsPoints(ignoredPoints);
            r.setAccuracyScore(accuracy);
        }
        
        try {
            r.setScoreDetail(objectMapper.writeValueAsString(payload));
        } catch (JsonProcessingException e) {
            log.error("Error serializing score detail", e);
            r.setScoreDetail("{}");
        }
        
        Long id = scoreRecordRepository.save(r);
        log.info("Saved submission with ID: {}", id);
        return id;
    }

    @Transactional
    public void updateSubmission(Long id, Map<String, Object> payload) {
        ScoreRecord r = scoreRecordRepository.findById(id);
        if (r != null) {
            r.setTotalScore((Integer) payload.get("scoreTotal"));
            try {
                r.setScoreDetail(objectMapper.writeValueAsString(payload));
            } catch (JsonProcessingException e) {
                // ignore
            }
            scoreRecordRepository.update(r);
        }
    }
}

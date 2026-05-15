package com.example.demo.controller;

import com.example.demo.entity.ScoreRecord;
import com.example.demo.service.AssignmentService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/assignments")
public class AssignmentController {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(AssignmentController.class);

    private final AssignmentService assignmentService;

    public AssignmentController(AssignmentService assignmentService) {
        this.assignmentService = assignmentService;
    }

    @GetMapping
    public List<Map<String, Object>> list() {
        return assignmentService.getAllAssignments();
    }

    @GetMapping("/{id}")
    public Map<String, Object> detail(@PathVariable Long id) {
        Map<String, Object> detail = assignmentService.getAssignmentById(id);
        if (detail == null) {
            throw new RuntimeException("Assignment not found");
        }
        return detail;
    }

    @PostMapping
    public Map<String, Object> create(@RequestBody Map<String, Object> payload) {
        log.info("Received create assignment request: {}", payload);
        Long id = assignmentService.createAssignment(payload);
        log.info("Created assignment with ID: {}", id);
        return Map.of("id", id);
    }

    @PutMapping("/{id}")
    public void update(@PathVariable Long id, @RequestBody Map<String, Object> payload) {
        assignmentService.updateAssignment(id, payload);
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {
        assignmentService.deleteAssignment(id);
    }

    @GetMapping("/{id}/submissions")
    public List<ScoreRecord> submissions(@PathVariable Long id) {
        return assignmentService.getSubmissions(id);
    }

    @PostMapping("/{id}/submissions")
    public Map<String, Object> createSubmission(@PathVariable Long id, @RequestBody Map<String, Object> payload) {
        Long rid = assignmentService.saveSubmission(id, payload);
        return Map.of("id", rid);
    }

    @PutMapping("/submissions/{id}")
    public void updateSubmission(@PathVariable Long id, @RequestBody Map<String, Object> payload) {
        assignmentService.updateSubmission(id, payload);
    }
}

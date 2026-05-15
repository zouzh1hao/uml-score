package com.example.demo.controller;

import com.example.demo.dto.ScoreRequest;
import com.example.demo.dto.ScoreResponse;
import com.example.demo.entity.Rubric;
import com.example.demo.entity.RubricItem;
import com.example.demo.repository.RubricRepository;
import com.example.demo.service.GeminiAiService;
import com.example.demo.service.OpenAiService;
import com.example.demo.service.QwenAiService;
import com.example.demo.service.VisionService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
public class AiController {

    private final ChatModel chatModel;
    private final VisionService visionService;
    private final QwenAiService qwenAiService;
    private final GeminiAiService geminiAiService;
    private final OpenAiService openAiService;
    private final ObjectMapper objectMapper;
    private final RubricRepository rubricRepository;

    public AiController(ChatModel chatModel, VisionService visionService, QwenAiService qwenAiService, GeminiAiService geminiAiService, OpenAiService openAiService, RubricRepository rubricRepository) {
        this.chatModel = chatModel;
        this.visionService = visionService;
        this.qwenAiService = qwenAiService;
        this.geminiAiService = geminiAiService;
        this.openAiService = openAiService;
        this.rubricRepository = rubricRepository;
        this.objectMapper = new ObjectMapper();
    }

    @GetMapping("/api/ai/chat")
    public Map<String, String> chat(@RequestParam(value = "message", defaultValue = "Hello DeepSeek") String message) {
        String response = chatModel.call(message);
        return Map.of("response", response);
    }

    @PostMapping("/api/ai/score")
    public ScoreResponse score(@RequestBody ScoreRequest request) {
        // Check if using Qwen (Multimodal)
        boolean isQwen = request.getExtra() != null && (request.getExtra().contains("Qwen") || request.getExtra().contains("qwen"));

        // Check if using Gemini (Multimodal)
        boolean isGemini = request.getExtra() != null && (request.getExtra().contains("Gemini") || request.getExtra().contains("gemini"));

        // Check if using OpenAI (Multimodal)
        boolean isOpenAi = request.getExtra() != null && (request.getExtra().contains("OpenAI") || request.getExtra().contains("openai"));

        if (isQwen || isGemini || isOpenAi) {
            // Load rules first
            loadRules(request);
            
            // Build Prompt
            String contentPlaceholder = StringUtils.hasText(request.getText()) ? request.getText() : "（请参考附图）";
            String promptText = buildScorePrompt(request, contentPlaceholder);
            
            // Log for debugging
            System.out.println("Calling Multimodal Model with Prompt length: " + promptText.length());
            System.out.println("Has Image: " + (StringUtils.hasText(request.getImage()) ? "Yes" : "No"));
            
            String aiResponse;
            try {
                if (isQwen) {
                    aiResponse = qwenAiService.callQwen("", promptText, request.getImage());
                } else if (isGemini) {
                    aiResponse = geminiAiService.callGemini("", promptText, request.getImage());
                } else {
                    aiResponse = openAiService.callOpenAi("", promptText, request.getImage());
                }
            } catch (Exception e) {
                System.err.println("Error calling Multimodal AI:");
                e.printStackTrace();
                ScoreResponse errorResponse = new ScoreResponse();
                errorResponse.setScore(0.0);
                errorResponse.setSummary("调用 AI API 失败: " + e.getMessage());
                errorResponse.setRuleScores(new ArrayList<>());
                errorResponse.setDeductions(new ArrayList<>());
                return errorResponse;
            }
            
            System.out.println("AI Response: " + aiResponse);
            
            return parseAiResponse(aiResponse);
        }

        // Default Logic (DeepSeek / Text-Only or Vision->Text)
        // 1. Prepare UML content (Text or Image -> Text)
        String umlContent = request.getText();
        if (!StringUtils.hasText(umlContent) && StringUtils.hasText(request.getImage())) {
            // Convert Image to Text using Vision Service
            umlContent = visionService.parseImageToText(request.getImage(), request.getAssignmentType());
            
            // Clean up markdown if present in vision response
            if (umlContent != null) {
                umlContent = umlContent.trim();
                if (umlContent.startsWith("```plantuml")) {
                    umlContent = umlContent.substring(11);
                } else if (umlContent.startsWith("```")) {
                    umlContent = umlContent.substring(3);
                }
                if (umlContent.endsWith("```")) {
                    umlContent = umlContent.substring(0, umlContent.length() - 3);
                }
                umlContent = umlContent.trim();
            }
        }

        if (!StringUtils.hasText(umlContent)) {
            throw new IllegalArgumentException("No valid UML content provided (text or image).");
        }

        // 2. Load rules from DB if assignmentId is present
        loadRules(request);

        // 3. Build Prompt for DeepSeek
        String promptText = buildScorePrompt(request, umlContent);

        // 4. Call DeepSeek
        System.out.println("Calling DeepSeek Model with Prompt length: " + promptText.length());
        String aiResponse = null;
        try {
            aiResponse = chatModel.call(new Prompt(promptText)).getResult().getOutput().getText();
            System.out.println("DeepSeek Response successful.");
        } catch (Exception e) {
            System.err.println("Error calling DeepSeek AI:");
            e.printStackTrace();
            // Return a structured error response instead of completely failing
            ScoreResponse errorResponse = new ScoreResponse();
            errorResponse.setScore(0.0);
            errorResponse.setSummary("调用 DeepSeek API 失败: " + e.getMessage());
            errorResponse.setRuleScores(new ArrayList<>());
            errorResponse.setDeductions(new ArrayList<>());
            return errorResponse;
        }

        // 5. Parse Response to JSON
        return parseAiResponse(aiResponse);
    }

    private void loadRules(ScoreRequest request) {
        if (request.getAssignmentId() != null && (request.getRules() == null || request.getRules().isEmpty())) {
            Rubric r = rubricRepository.findByAssignmentId(request.getAssignmentId());
            if (r != null) {
                List<RubricItem> items = rubricRepository.findItemsByRubricId(r.getId());
                if (!items.isEmpty()) {
                    List<ScoreRequest.RuleItem> ruleItems = items.stream().map(i -> {
                        ScoreRequest.RuleItem ri = new ScoreRequest.RuleItem();
                        ri.setTitle(i.getItemName());
                        ri.setSuggestion(i.getSuggestedAnswer());
                        ri.setScoring(i.getScoreRule());
                        return ri;
                    }).collect(Collectors.toList());
                    request.setRules(ruleItems);
                }
            }
        }
    }

    private String buildScorePrompt(ScoreRequest request, String umlContent) {
        StringBuilder sb = new StringBuilder();
        sb.append("你是一个专业的UML建模助教。请根据以下评分规则对学生提交的UML模型进行评分。\n");
        sb.append("作业类型：").append(request.getAssignmentType()).append("\n");
        sb.append("作业额外说明：").append(request.getExtra()).append("\n\n");
        
        sb.append("【评分规则】\n");
        if (request.getRules() != null) {
            for (ScoreRequest.RuleItem rule : request.getRules()) {
                sb.append("- ").append(rule.getTitle()).append(": ");
                sb.append("参考: ").append(rule.getSuggestion()).append(", ");
                sb.append("扣分标准: ").append(rule.getScoring()).append("\n");
            }
        }

        // Add user feedback for re-scoring
        if ((request.getIgnoredDeductions() != null && !request.getIgnoredDeductions().isEmpty()) || 
            (request.getAcceptedDeductions() != null && !request.getAcceptedDeductions().isEmpty()) ||
            (request.getDeductionsFeedback() != null && !request.getDeductionsFeedback().isEmpty()) ||
            (request.getSupplementaryInstruction() != null && !request.getSupplementaryInstruction().isEmpty())) {
            
            sb.append("\n【用户反馈与修正指令】\n");
            sb.append("这是针对你上一轮评分结果的用户反馈，请根据以下指示重新调整评分：\n");
            
            // "ignoredDeductions" in frontend actually means deductions that were UNCHECKED (user thinks they are unreasonable).
            // We need to clarify to the LLM that these should be ignored OR adjusted.
            if (request.getIgnoredDeductions() != null && !request.getIgnoredDeductions().isEmpty()) {
                sb.append("1. 以下扣分点被用户取消了勾选，请仔细阅读用户的修改意见。如果用户认为不该扣分，请取消该扣分项；如果用户认为扣分过重（例如指出应该扣X分），请将该扣分项保留但调整为用户期望的扣分值：\n");
                for (String deduction : request.getIgnoredDeductions()) {
                    sb.append("   - ").append(deduction).append("\n");
                }
            }
            
            if (request.getDeductionsFeedback() != null && !request.getDeductionsFeedback().isEmpty()) {
                sb.append("2. 用户对以上取消勾选的扣分点提供了【修改意见】，请务必遵从用户的理由和期望的分值：\n");
                for (ScoreRequest.DeductionFeedback df : request.getDeductionsFeedback()) {
                    sb.append("   - 原扣分点: ").append(df.getDeduction()).append("\n");
                    sb.append("     用户理由: ").append(df.getFeedback()).append("\n");
                }
            }
            
            // We also need to tell the LLM to KEEP the deductions that the user DID NOT ignore (the ones they accepted).
            if (request.getAcceptedDeductions() != null && !request.getAcceptedDeductions().isEmpty()) {
                sb.append("3. 以下扣分点被用户标记为【合理】，请你在本次评分中**务必保留这些扣分项及分值**：\n");
                for (String deduction : request.getAcceptedDeductions()) {
                    sb.append("   - ").append(deduction).append("\n");
                }
            } else {
                sb.append("3. 除了上述被标记为不合理的扣分点外，请保持上一轮评分中合理的扣分项。\n");
            }
            
            if (request.getSupplementaryInstruction() != null && !request.getSupplementaryInstruction().isEmpty()) {
                sb.append("4. 用户补充说明：").append(request.getSupplementaryInstruction()).append("\n");
            }
        }

        sb.append("\n【学生提交的模型内容】\n");
        sb.append(umlContent).append("\n\n");

        sb.append("【输出要求】\n");
        sb.append("1. **绝对的数学一致性约束**：你给出的 `score`（总分）必须**精确等于** 100 减去 `deductions` 列表中所有扣分值的总和。\n");
        sb.append("2. 无论你认为整体情况多好或多差，如果 `deductions` 里有扣分，总分必须相应减少。如果总分是 85，那么 `deductions` 里的扣分加起来必须刚好是 15 分。\n");
        sb.append("3. **极其严格的扣分点格式要求**：`deductions` 列表中的每一项都必须详细说明**具体的扣分理由**，并以“ (扣X分)”结尾。绝不允许只有一两个字（如“缺少用例”）。\n");
        sb.append("   - **正确格式示例**：“图中缺少了管理员审核订单的关键用例，导致业务流程不完整 (扣2.5分)”\n");
        sb.append("   - **正确格式示例**：“订单类(Order)缺少与客户类(Customer)的关联关系，且未定义订单状态属性 (扣5分)”\n");
        sb.append("   - **错误格式示例**：“缺少用例 (扣2.5分)”或“关系错误 (扣5分)”或“-2.5”\n");
        sb.append("4. 请严格按照以下JSON格式输出，不要包含Markdown代码块标记（```json ... ```），直接输出JSON字符串：\n");
        sb.append("{\n");
        sb.append("  \"score\": 0-100的总分（必须等于 100 - 所有扣分项分值之和）,\n");
        sb.append("  \"summary\": \"简短的综合评价\",\n");
        sb.append("  \"ruleScores\": [\n");
        sb.append("    { \"title\": \"规则项名称\", \"score\": 该项得分百分比(0-100), \"reason\": \"得分或扣分理由\" }\n");
        sb.append("  ],\n");
        sb.append("  \"deductions\": [ \"详细具体的扣分理由描述，说明缺少什么或错在哪里 (扣X分)\" ]\n");
        sb.append("}");
        
        return sb.toString();
    }

    private ScoreResponse parseAiResponse(String aiResponse) {
        try {
            // Clean up markdown if present
            String json = aiResponse.trim();
            if (json.startsWith("```json")) {
                json = json.substring(7);
            }
            if (json.startsWith("```")) {
                json = json.substring(3);
            }
            if (json.endsWith("```")) {
                json = json.substring(0, json.length() - 3);
            }
            
            ScoreResponse response = objectMapper.readValue(json, ScoreResponse.class);
            
            // Post-process to guarantee mathematical consistency
            if (response.getDeductions() != null) {
                double totalDeductions = 0;
                for (String deduction : response.getDeductions()) {
                    // Extract number from "(扣X分)" or "-X分"
                    java.util.regex.Pattern pattern = java.util.regex.Pattern.compile("扣(\\d+(?:\\.\\d+)?)分");
                    java.util.regex.Matcher matcher = pattern.matcher(deduction);
                    if (matcher.find()) {
                        totalDeductions += Double.parseDouble(matcher.group(1));
                    } else {
                        // try to find any number in the string if standard format fails
                        java.util.regex.Pattern backupPattern = java.util.regex.Pattern.compile("(\\d+(?:\\.\\d+)?)\\s*分");
                        java.util.regex.Matcher backupMatcher = backupPattern.matcher(deduction);
                        if (backupMatcher.find()) {
                            totalDeductions += Double.parseDouble(backupMatcher.group(1));
                        }
                    }
                }
                
                // Force score to be exactly 100 - deductions.
                // We use Math.round to avoid floating point precision issues (e.g., 99.99999)
                double enforcedScore = Math.max(0, 100.0 - totalDeductions);
                response.setScore(Math.round(enforcedScore * 10.0) / 10.0);
            }
            
            return response;
        } catch (Exception e) {
            // Fallback if JSON parsing fails
            ScoreResponse fallback = new ScoreResponse();
            fallback.setScore(0.0);
            fallback.setSummary("AI响应解析失败，原始响应：" + aiResponse);
            fallback.setRuleScores(new ArrayList<>());
            fallback.setDeductions(new ArrayList<>());
            return fallback;
        }
    }
}

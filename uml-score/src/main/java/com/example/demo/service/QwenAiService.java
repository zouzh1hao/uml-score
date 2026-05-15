package com.example.demo.service;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

@Service
public class QwenAiService {

    @Value("${qwen.api.base-url}")
    private String baseUrl;

    @Value("${qwen.api.key}")
    private String apiKey;

    @Value("${qwen.api.model}")
    private String model;

    private final RestClient restClient;

    public QwenAiService(RestClient.Builder restClientBuilder) {
        this.restClient = restClientBuilder.build();
    }

    public String callQwen(String systemPrompt, String userText, String base64Image) {
        QwenRequest request = new QwenRequest();
        request.setModel(model);
        request.setEnableThinking(false); // Disable reasoning/thinking mode

        List<QwenMessage> messages = new java.util.ArrayList<>();

        // Add System Message
        QwenMessage systemMessage = new QwenMessage();
        systemMessage.setRole("system");
        systemMessage.setContent(systemPrompt);
        messages.add(systemMessage);

        // Add User Message
        QwenMessage userMessage = new QwenMessage();
        userMessage.setRole("user");
        
        List<Map<String, Object>> userContents = new java.util.ArrayList<>();
        
        if (base64Image != null && !base64Image.isEmpty()) {
            // Ensure base64 string is properly formatted as a data URL
            String imageUrl = base64Image.startsWith("data:") ? base64Image : "data:image/jpeg;base64," + base64Image;
            userContents.add(Map.of("type", "image_url", "image_url", Map.of("url", imageUrl)));
        }

        // Ensure userText is not null or empty
        String finalText = (userText == null || userText.isEmpty()) ? "请分析图片内容" : userText;
        userContents.add(Map.of("type", "text", "text", finalText));
        
        userMessage.setContent(userContents);
        messages.add(userMessage);

        request.setMessages(messages);

        try {
            System.out.println("Qwen Request URL: " + baseUrl + "/chat/completions");
            System.out.println("Qwen Request Model: " + model);
            
            QwenResponse response = restClient.post()
                    .uri(baseUrl + "/chat/completions")
                    .header("Authorization", "Bearer " + apiKey)
                    //.header("X-DashScope-WorkSpace", "default") // Removed workspace header to fix 403 error
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(QwenResponse.class);

            if (response != null && response.getChoices() != null && !response.getChoices().isEmpty()) {
                QwenChoice choice = response.getChoices().get(0);
                String content = choice.getMessage().getContentString();
                String reasoning = choice.getMessage().getReasoningContent();
                
                if (reasoning != null && !reasoning.isEmpty()) {
                    System.out.println("\n" + "=".repeat(20) + "Qwen 思考过程" + "=".repeat(20) + "\n");
                    System.out.println(reasoning);
                    System.out.println("\n" + "=".repeat(20) + "Qwen 思考结束" + "=".repeat(20) + "\n");
                }
                
                return content;
            }
        } catch (Exception e) {
            System.err.println("Error calling Qwen AI:");
            e.printStackTrace(); // Log stack trace
            return "Error calling Qwen AI: " + e.getMessage();
        }

        return "Error: No response from Qwen AI";
    }

    // Inner DTOs
    public static class QwenRequest {
        private String model;
        private List<QwenMessage> messages;
        @JsonProperty("enable_thinking")
        private boolean enableThinking;

        public String getModel() { return model; }
        public void setModel(String model) { this.model = model; }
        public List<QwenMessage> getMessages() { return messages; }
        public void setMessages(List<QwenMessage> messages) { this.messages = messages; }
        public boolean isEnableThinking() { return enableThinking; }
        public void setEnableThinking(boolean enableThinking) { this.enableThinking = enableThinking; }
    }

    public static class QwenMessage {
        private String role;
        private Object content; // String or List<Map>
        @JsonProperty("reasoning_content") // For response
        private String reasoningContent;

        public String getRole() { return role; }
        public void setRole(String role) { this.role = role; }
        public Object getContent() { return content; }
        public void setContent(Object content) { this.content = content; }
        public String getReasoningContent() { return reasoningContent; }
        public void setReasoningContent(String reasoningContent) { this.reasoningContent = reasoningContent; }
        
        public String getContentString() {
            if (content instanceof String) {
                return (String) content;
            }
            return null;
        }
    }

    public static class QwenResponse {
        private List<QwenChoice> choices;
        public List<QwenChoice> getChoices() { return choices; }
        public void setChoices(List<QwenChoice> choices) { this.choices = choices; }
    }

    public static class QwenChoice {
        private QwenMessage message;
        public QwenMessage getMessage() { return message; }
        public void setMessage(QwenMessage message) { this.message = message; }
    }
}

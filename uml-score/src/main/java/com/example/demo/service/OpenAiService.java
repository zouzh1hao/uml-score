package com.example.demo.service;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

@Service
public class OpenAiService {

    @Value("${openai.api.base-url}")
    private String baseUrl;

    @Value("${openai.api.key}")
    private String apiKey;

    @Value("${openai.api.model}")
    private String model;

    private final RestClient restClient;

    public OpenAiService(RestClient.Builder restClientBuilder) {
        this.restClient = restClientBuilder.build();
    }

    public String callOpenAi(String systemPrompt, String userText, String base64Image) {
        OpenAiRequest request = new OpenAiRequest();
        request.setModel(model);
        
        OpenAiMessage userMessage = new OpenAiMessage();
        userMessage.setRole("user");
        
        List<Map<String, Object>> userContents = new java.util.ArrayList<>();
        
        // Add text first
        String fullUserText = (systemPrompt != null && !systemPrompt.isEmpty()) 
                ? systemPrompt + "\n\n" + (userText != null ? userText : "请分析图片内容") 
                : (userText != null && !userText.isEmpty() ? userText : "请分析图片内容");
        
        userContents.add(Map.of("type", "text", "text", fullUserText));
        
        if (base64Image != null && !base64Image.isEmpty()) {
            // Ensure base64 string is properly formatted as a data URL
            String imageUrl = base64Image.startsWith("data:") ? base64Image : "data:image/jpeg;base64," + base64Image;
            userContents.add(Map.of("type", "image_url", "image_url", Map.of("url", imageUrl)));
        }
        
        // Some models or APIs strictly expect string content if no image is present.
        // Let's use the array format only if there's an image, otherwise use plain string.
        if (base64Image != null && !base64Image.isEmpty()) {
            userMessage.setContent(userContents);
        } else {
            userMessage.setContent(fullUserText);
        }

        request.setMessages(List.of(userMessage));
        request.setStream(false); // Ensure streaming is off
        
        // Print request for debugging
        try {
            System.out.println("OpenAI Request URL: " + baseUrl + "/chat/completions");
            System.out.println("OpenAI Request Model: " + model);
            System.out.println("OpenAI Request Auth: Bearer " + (apiKey != null ? apiKey.substring(0, Math.min(10, apiKey.length())) + "..." : "null"));
        } catch (Exception e) {}

        try {
            OpenAiResponse response = restClient.post()
                    .uri(baseUrl + "/chat/completions")
                    .header("Authorization", "Bearer " + apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(OpenAiResponse.class);
            
            if (response != null && response.getChoices() != null && !response.getChoices().isEmpty()) {
                OpenAiChoice choice = response.getChoices().get(0);
                if (choice.getMessage() != null) {
                    System.out.println("OpenAI Response successful.");
                    return choice.getMessage().getContentString();
                } else {
                    System.out.println("OpenAI Response has empty message.");
                }
            } else {
                System.out.println("OpenAI Response has empty choices. Raw response might be different.");
            }
        } catch (Exception e) {
            System.err.println("Error calling OpenAI:");
            e.printStackTrace();
            return "Error calling OpenAI: " + e.getMessage();
        }

        return "Error: No response from OpenAI or unexpected format.";
    }

    // Inner DTOs
    public static class OpenAiRequest {
        private String model;
        private List<OpenAiMessage> messages;
        private Boolean stream;

        public String getModel() { return model; }
        public void setModel(String model) { this.model = model; }
        public List<OpenAiMessage> getMessages() { return messages; }
        public void setMessages(List<OpenAiMessage> messages) { this.messages = messages; }
        public Boolean getStream() { return stream; }
        public void setStream(Boolean stream) { this.stream = stream; }
    }

    public static class OpenAiMessage {
        private String role;
        private Object content; // String or List<Map>

        public String getRole() { return role; }
        public void setRole(String role) { this.role = role; }
        public Object getContent() { return content; }
        public void setContent(Object content) { this.content = content; }
        
        public String getContentString() {
            if (content instanceof String) {
                return (String) content;
            }
            // Add fallback for models that might return text as a map or array despite request format
            if (content != null) {
                try {
                    return new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(content);
                } catch (Exception e) {
                    return content.toString();
                }
            }
            return null;
        }
    }

    public static class OpenAiResponse {
        private List<OpenAiChoice> choices;
        public List<OpenAiChoice> getChoices() { return choices; }
        public void setChoices(List<OpenAiChoice> choices) { this.choices = choices; }
    }

    public static class OpenAiChoice {
        private OpenAiMessage message;
        public OpenAiMessage getMessage() { return message; }
        public void setMessage(OpenAiMessage message) { this.message = message; }
    }
}

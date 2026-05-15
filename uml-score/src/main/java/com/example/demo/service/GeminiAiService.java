package com.example.demo.service;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

@Service
public class GeminiAiService {

    @Value("${gemini.api.base-url}")
    private String baseUrl;

    @Value("${gemini.api.key}")
    private String apiKey;

    @Value("${gemini.api.model}")
    private String model;

    private final RestClient restClient;

    public GeminiAiService(RestClient.Builder restClientBuilder) {
        this.restClient = restClientBuilder.build();
    }

    public String callGemini(String systemPrompt, String userText, String base64Image) {
        GeminiRequest request = new GeminiRequest();
        request.setModel(model);
        request.setStream(false);

        // Gemini via 302.ai / OpenAI compatible endpoint usually supports system messages
        // But the example showed user message with content array.
        // Let's combine system prompt into user message or use system role if supported.
        // The example uses "role": "user" with content array.
        // We will prepend system prompt to user text for simplicity and compatibility.
        
        GeminiMessage userMessage = new GeminiMessage();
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

        try {
            System.out.println("Gemini Request URL: " + baseUrl + "/chat/completions");
            System.out.println("Gemini Request Model: " + model);
            
            // Log payload size for debugging
            ObjectMapper mapper = new ObjectMapper();
            String payloadJson = mapper.writeValueAsString(request);
            System.out.println("Gemini Request Payload Size: " + payloadJson.length() + " bytes");
            
            GeminiResponse response = restClient.post()
                    .uri(baseUrl + "/chat/completions")
                    .header("Authorization", "Bearer " + apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    // 增加错误处理，防止非200状态码导致直接抛出异常而无法读取具体错误信息
                    .onStatus(status -> status.isError(), (req, res) -> {
                        String errorBody = new String(res.getBody().readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
                        System.err.println("Gemini API Error [" + res.getStatusCode() + "]: " + errorBody);
                        throw new RuntimeException("API returned " + res.getStatusCode() + ": " + errorBody);
                    })
                    .body(GeminiResponse.class);

            if (response != null && response.getChoices() != null && !response.getChoices().isEmpty()) {
                GeminiChoice choice = response.getChoices().get(0);
                if (choice.getMessage() != null) {
                    System.out.println("Gemini Response successful.");
                    return choice.getMessage().getContentString();
                } else {
                    System.out.println("Gemini Response has empty message.");
                }
            } else {
                System.out.println("Gemini Response has empty choices.");
            }
        } catch (Exception e) {
            System.err.println("Error calling Gemini AI:");
            e.printStackTrace();
            return "Error calling Gemini AI: " + e.getMessage();
        }

        return "Error: No response from Gemini AI";
    }

    // Inner DTOs
    public static class GeminiRequest {
        private String model;
        private boolean stream;
        private List<GeminiMessage> messages;

        public String getModel() { return model; }
        public void setModel(String model) { this.model = model; }
        public boolean isStream() { return stream; }
        public void setStream(boolean stream) { this.stream = stream; }
        public List<GeminiMessage> getMessages() { return messages; }
        public void setMessages(List<GeminiMessage> messages) { this.messages = messages; }
    }

    public static class GeminiMessage {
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

    public static class GeminiResponse {
        private List<GeminiChoice> choices;
        public List<GeminiChoice> getChoices() { return choices; }
        public void setChoices(List<GeminiChoice> choices) { this.choices = choices; }
    }

    public static class GeminiChoice {
        private GeminiMessage message;
        public GeminiMessage getMessage() { return message; }
        public void setMessage(GeminiMessage message) { this.message = message; }
    }
}

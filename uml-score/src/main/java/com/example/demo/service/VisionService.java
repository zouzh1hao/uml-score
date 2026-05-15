package com.example.demo.service;

public interface VisionService {
    /**
     * Parse an image (Base64) to a text description (e.g., PlantUML or natural language).
     * @param base64Image The base64 encoded image string.
     * @param assignmentType The type of UML diagram (optional hint).
     * @return The text description of the UML diagram.
     */
    String parseImageToText(String base64Image, String assignmentType);
}

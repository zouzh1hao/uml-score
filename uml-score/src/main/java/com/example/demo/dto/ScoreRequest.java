package com.example.demo.dto;

import java.util.List;

public class ScoreRequest {
    private Long assignmentId;
    private String assignmentType;
    private String text;
    private String image; // Base64
    private String audio; // Base64 (reserved)
    private String fileName;
    private String mimeType;
    private List<RuleItem> rules;
    private String extra;
    private List<String> ignoredDeductions; // List of deductions user marked as unreasonable
    private List<String> acceptedDeductions; // List of deductions user marked as reasonable
    private List<DeductionFeedback> deductionsFeedback; // User's feedback for specific deductions
    private String supplementaryInstruction; // User's additional instruction for re-scoring

    public static class DeductionFeedback {
        private String deduction;
        private String feedback;

        public String getDeduction() { return deduction; }
        public void setDeduction(String deduction) { this.deduction = deduction; }
        public String getFeedback() { return feedback; }
        public void setFeedback(String feedback) { this.feedback = feedback; }
    }

    public static class RuleItem {
        private String title;
        private String suggestion;
        private String scoring;

        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getSuggestion() { return suggestion; }
        public void setSuggestion(String suggestion) { this.suggestion = suggestion; }
        public String getScoring() { return scoring; }
        public void setScoring(String scoring) { this.scoring = scoring; }
    }

    // Getters and Setters
    public Long getAssignmentId() { return assignmentId; }
    public void setAssignmentId(Long assignmentId) { this.assignmentId = assignmentId; }
    public String getAssignmentType() { return assignmentType; }
    public void setAssignmentType(String assignmentType) { this.assignmentType = assignmentType; }
    public String getText() { return text; }
    public void setText(String text) { this.text = text; }
    public String getImage() { return image; }
    public void setImage(String image) { this.image = image; }
    public String getAudio() { return audio; }
    public void setAudio(String audio) { this.audio = audio; }
    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }
    public String getMimeType() { return mimeType; }
    public void setMimeType(String mimeType) { this.mimeType = mimeType; }
    public List<RuleItem> getRules() { return rules; }
    public void setRules(List<RuleItem> rules) { this.rules = rules; }
    public String getExtra() { return extra; }
    public void setExtra(String extra) { this.extra = extra; }
    public List<String> getIgnoredDeductions() { return ignoredDeductions; }
    public void setIgnoredDeductions(List<String> ignoredDeductions) { this.ignoredDeductions = ignoredDeductions; }
    public List<String> getAcceptedDeductions() { return acceptedDeductions; }
    public void setAcceptedDeductions(List<String> acceptedDeductions) { this.acceptedDeductions = acceptedDeductions; }
    public List<DeductionFeedback> getDeductionsFeedback() { return deductionsFeedback; }
    public void setDeductionsFeedback(List<DeductionFeedback> deductionsFeedback) { this.deductionsFeedback = deductionsFeedback; }
    public String getSupplementaryInstruction() { return supplementaryInstruction; }
    public void setSupplementaryInstruction(String supplementaryInstruction) { this.supplementaryInstruction = supplementaryInstruction; }
}

package com.example.demo.dto;

import java.util.List;

public class ScoreResponse {
    private Double score;
    private String summary;
    private List<RuleScore> ruleScores;
    private List<String> deductions;

    public static class RuleScore {
        private String title;
        private Double score; // 0-100
        private String reason;

        public RuleScore() {}
        public RuleScore(String title, Double score, String reason) {
            this.title = title;
            this.score = score;
            this.reason = reason;
        }

        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public Double getScore() { return score; }
        public void setScore(Double score) { this.score = score; }
        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
    }

    public Double getScore() { return score; }
    public void setScore(Double score) { this.score = score; }
    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }
    public List<RuleScore> getRuleScores() { return ruleScores; }
    public void setRuleScores(List<RuleScore> ruleScores) { this.ruleScores = ruleScores; }
    public List<String> getDeductions() { return deductions; }
    public void setDeductions(List<String> deductions) { this.deductions = deductions; }
}

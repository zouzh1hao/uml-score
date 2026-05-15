package com.example.demo.entity;

public class RubricItem {
    private Long id;
    private Long rubricId;
    private String itemName;
    private String suggestedAnswer;
    private String scoreRule;
    private Integer maxScore;

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getRubricId() { return rubricId; }
    public void setRubricId(Long rubricId) { this.rubricId = rubricId; }
    public String getItemName() { return itemName; }
    public void setItemName(String itemName) { this.itemName = itemName; }
    public String getSuggestedAnswer() { return suggestedAnswer; }
    public void setSuggestedAnswer(String suggestedAnswer) { this.suggestedAnswer = suggestedAnswer; }
    public String getScoreRule() { return scoreRule; }
    public void setScoreRule(String scoreRule) { this.scoreRule = scoreRule; }
    public Integer getMaxScore() { return maxScore; }
    public void setMaxScore(Integer maxScore) { this.maxScore = maxScore; }
}

package com.example.demo.entity;

import java.time.LocalDateTime;

public class ScoreRecord {
    private Long id;
    private Long assignmentId;
    private String assignmentName;
    private String studentId;
    private String studentName;
    private Integer totalScore;
    private String scoreDetail; // JSON string
    private LocalDateTime submitTime;
    private Integer initialScore;
    private Integer ignoredDeductionsPoints;
    private Double accuracyScore;

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getAssignmentId() { return assignmentId; }
    public void setAssignmentId(Long assignmentId) { this.assignmentId = assignmentId; }
    public String getAssignmentName() { return assignmentName; }
    public void setAssignmentName(String assignmentName) { this.assignmentName = assignmentName; }
    public String getStudentId() { return studentId; }
    public void setStudentId(String studentId) { this.studentId = studentId; }
    public String getStudentName() { return studentName; }
    public void setStudentName(String studentName) { this.studentName = studentName; }
    public Integer getTotalScore() { return totalScore; }
    public void setTotalScore(Integer totalScore) { this.totalScore = totalScore; }
    public String getScoreDetail() { return scoreDetail; }
    public void setScoreDetail(String scoreDetail) { this.scoreDetail = scoreDetail; }
    public LocalDateTime getSubmitTime() { return submitTime; }
    public void setSubmitTime(LocalDateTime submitTime) { this.submitTime = submitTime; }
    public Integer getInitialScore() { return initialScore; }
    public void setInitialScore(Integer initialScore) { this.initialScore = initialScore; }
    public Integer getIgnoredDeductionsPoints() { return ignoredDeductionsPoints; }
    public void setIgnoredDeductionsPoints(Integer ignoredDeductionsPoints) { this.ignoredDeductionsPoints = ignoredDeductionsPoints; }
    public Double getAccuracyScore() { return accuracyScore; }
    public void setAccuracyScore(Double accuracyScore) { this.accuracyScore = accuracyScore; }
}

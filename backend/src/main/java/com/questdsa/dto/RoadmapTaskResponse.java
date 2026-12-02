package com.questdsa.dto;

public class RoadmapTaskResponse {
    private Long id;
    private Integer questionId;
    private String problem;
    private String difficulty;
    private String topic;
    private Integer topicId;
    private String section;
    private String link;
    private String leetcodeUrl;
    private String keyIdea;
    private String pattern;
    private String assignmentStatus; // PENDING, COMPLETED, SKIPPED
    private int displayOrder;
    private boolean completed;

    public RoadmapTaskResponse() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Integer getQuestionId() { return questionId; }
    public void setQuestionId(Integer questionId) { this.questionId = questionId; }

    public String getProblem() { return problem; }
    public void setProblem(String problem) { this.problem = problem; }

    public String getDifficulty() { return difficulty; }
    public void setDifficulty(String difficulty) { this.difficulty = difficulty; }

    public String getTopic() { return topic; }
    public void setTopic(String topic) { this.topic = topic; }

    public Integer getTopicId() { return topicId; }
    public void setTopicId(Integer topicId) { this.topicId = topicId; }

    public String getSection() { return section; }
    public void setSection(String section) { this.section = section; }

    public String getLink() { return link; }
    public void setLink(String link) {
        this.link = link;
        this.leetcodeUrl = link;
    }

    public String getLeetcodeUrl() { return leetcodeUrl; }
    public void setLeetcodeUrl(String leetcodeUrl) { this.leetcodeUrl = leetcodeUrl; }

    public String getKeyIdea() { return keyIdea; }
    public void setKeyIdea(String keyIdea) { this.keyIdea = keyIdea; }

    public String getPattern() { return pattern; }
    public void setPattern(String pattern) { this.pattern = pattern; }

    public String getAssignmentStatus() { return assignmentStatus; }
    public void setAssignmentStatus(String assignmentStatus) { this.assignmentStatus = assignmentStatus; }

    public int getDisplayOrder() { return displayOrder; }
    public void setDisplayOrder(int displayOrder) { this.displayOrder = displayOrder; }

    public boolean isCompleted() { return completed; }
    public void setCompleted(boolean completed) { this.completed = completed; }
}

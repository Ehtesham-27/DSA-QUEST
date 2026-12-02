package com.questdsa.dto;

public class TopicResponse {

    private Integer id;
    private int stepOrder;
    private String name;
    private String sectionsSummary;
    private String whyThisOrder;
    private int questionCount;

    public TopicResponse() {}

    public TopicResponse(Integer id, int stepOrder, String name, String sectionsSummary, String whyThisOrder, int questionCount) {
        this.id = id;
        this.stepOrder = stepOrder;
        this.name = name;
        this.sectionsSummary = sectionsSummary;
        this.whyThisOrder = whyThisOrder;
        this.questionCount = questionCount;
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public int getStepOrder() { return stepOrder; }
    public void setStepOrder(int stepOrder) { this.stepOrder = stepOrder; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getSectionsSummary() { return sectionsSummary; }
    public void setSectionsSummary(String sectionsSummary) { this.sectionsSummary = sectionsSummary; }

    public String getWhyThisOrder() { return whyThisOrder; }
    public void setWhyThisOrder(String whyThisOrder) { this.whyThisOrder = whyThisOrder; }

    public int getQuestionCount() { return questionCount; }
    public void setQuestionCount(int questionCount) { this.questionCount = questionCount; }
}

package com.questdsa.dto;

public class PatternResponse {
    private Integer id;
    private Integer patternNumber;
    private String topic;
    private String pattern;
    private String recognitionClues;
    private String coreIdea;
    private String typicalComplexity;
    private int problemCount;

    public PatternResponse() {}

    public PatternResponse(Integer id, Integer patternNumber, String topic, String pattern,
                           String recognitionClues, String coreIdea, String typicalComplexity, int problemCount) {
        this.id = id;
        this.patternNumber = patternNumber;
        this.topic = topic;
        this.pattern = pattern;
        this.recognitionClues = recognitionClues;
        this.coreIdea = coreIdea;
        this.typicalComplexity = typicalComplexity;
        this.problemCount = problemCount;
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public Integer getPatternNumber() { return patternNumber; }
    public void setPatternNumber(Integer patternNumber) { this.patternNumber = patternNumber; }

    public String getTopic() { return topic; }
    public void setTopic(String topic) { this.topic = topic; }

    public String getPattern() { return pattern; }
    public void setPattern(String pattern) { this.pattern = pattern; }

    public String getRecognitionClues() { return recognitionClues; }
    public void setRecognitionClues(String recognitionClues) { this.recognitionClues = recognitionClues; }

    public String getCoreIdea() { return coreIdea; }
    public void setCoreIdea(String coreIdea) { this.coreIdea = coreIdea; }

    public String getTypicalComplexity() { return typicalComplexity; }
    public void setTypicalComplexity(String typicalComplexity) { this.typicalComplexity = typicalComplexity; }

    public int getProblemCount() { return problemCount; }
    public void setProblemCount(int problemCount) { this.problemCount = problemCount; }
}

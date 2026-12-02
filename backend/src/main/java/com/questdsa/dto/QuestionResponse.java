package com.questdsa.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public class QuestionResponse {

    private Integer id;
    private String problem;
    private String topic;
    private Integer topicId;
    private String section;
    private String difficulty;
    private String link;
    private String keyIdea;
    private String pattern;

    public QuestionResponse() {}

    public QuestionResponse(Integer id, String problem, String topic, Integer topicId,
                            String section, String difficulty, String link, String keyIdea) {
        this.id = id;
        this.problem = problem;
        this.topic = topic;
        this.topicId = topicId;
        this.section = section;
        this.difficulty = difficulty;
        this.link = link;
        this.keyIdea = keyIdea;
    }

    public QuestionResponse(Integer id, String problem, String topic, Integer topicId,
                            String section, String difficulty, String link, String keyIdea, String pattern) {
        this(id, problem, topic, topicId, section, difficulty, link, keyIdea);
        this.pattern = pattern;
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public String getProblem() { return problem; }
    public void setProblem(String problem) { this.problem = problem; }

    @JsonProperty("problemName")
    public String getProblemName() { return problem; }

    @JsonProperty("title")
    public String getTitle() { return problem; }

    public String getTopic() { return topic; }
    public void setTopic(String topic) { this.topic = topic; }

    @JsonProperty("topicName")
    public String getTopicName() { return topic; }

    public Integer getTopicId() { return topicId; }
    public void setTopicId(Integer topicId) { this.topicId = topicId; }

    public String getSection() { return section; }
    public void setSection(String section) { this.section = section; }

    public String getDifficulty() { return difficulty; }
    public void setDifficulty(String difficulty) { this.difficulty = difficulty; }

    public String getLink() { return link; }
    public void setLink(String link) { this.link = link; }

    @JsonProperty("problemUrl")
    public String getProblemUrl() { return link; }

    @JsonProperty("leetcodeUrl")
    public String getLeetcodeUrl() { return link; }

    public String getKeyIdea() { return keyIdea; }
    public void setKeyIdea(String keyIdea) { this.keyIdea = keyIdea; }

    public String getPattern() { return pattern; }
    public void setPattern(String pattern) { this.pattern = pattern; }

    @JsonProperty("patternName")
    public String getPatternName() { return pattern; }
}

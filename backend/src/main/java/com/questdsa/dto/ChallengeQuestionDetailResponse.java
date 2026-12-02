package com.questdsa.dto;

import com.questdsa.entity.ProgressStatus;
import com.questdsa.entity.Question;

import java.time.LocalDate;

public class ChallengeQuestionDetailResponse {

    private Integer questionId;
    private String problem;
    private String topic;
    private String section;
    private Question.Difficulty difficulty;
    private String link;
    private String keyIdea;
    private int displayOrder;
    private ProgressStatus status;
    private String notes;
    private LocalDate dateSolved;
    private boolean markedForRevision;
    private boolean markedForReattempt;

    public ChallengeQuestionDetailResponse() {}

    public ChallengeQuestionDetailResponse(Integer questionId, String problem, String topic, String section,
                                           Question.Difficulty difficulty, String link, String keyIdea,
                                           int displayOrder, ProgressStatus status, String notes,
                                           LocalDate dateSolved, boolean markedForRevision, boolean markedForReattempt) {
        this.questionId = questionId;
        this.problem = problem;
        this.topic = topic;
        this.section = section;
        this.difficulty = difficulty;
        this.link = link;
        this.keyIdea = keyIdea;
        this.displayOrder = displayOrder;
        this.status = status;
        this.notes = notes;
        this.dateSolved = dateSolved;
        this.markedForRevision = markedForRevision;
        this.markedForReattempt = markedForReattempt;
    }

    public Integer getQuestionId() { return questionId; }
    public void setQuestionId(Integer questionId) { this.questionId = questionId; }

    public String getProblem() { return problem; }
    public void setProblem(String problem) { this.problem = problem; }

    public String getTopic() { return topic; }
    public void setTopic(String topic) { this.topic = topic; }

    public String getSection() { return section; }
    public void setSection(String section) { this.section = section; }

    public Question.Difficulty getDifficulty() { return difficulty; }
    public void setDifficulty(Question.Difficulty difficulty) { this.difficulty = difficulty; }

    public String getLink() { return link; }
    public void setLink(String link) { this.link = link; }

    public String getKeyIdea() { return keyIdea; }
    public void setKeyIdea(String keyIdea) { this.keyIdea = keyIdea; }

    public int getDisplayOrder() { return displayOrder; }
    public void setDisplayOrder(int displayOrder) { this.displayOrder = displayOrder; }

    public ProgressStatus getStatus() { return status; }
    public void setStatus(ProgressStatus status) { this.status = status; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public LocalDate getDateSolved() { return dateSolved; }
    public void setDateSolved(LocalDate dateSolved) { this.dateSolved = dateSolved; }

    public boolean isMarkedForRevision() { return markedForRevision; }
    public void setMarkedForRevision(boolean markedForRevision) { this.markedForRevision = markedForRevision; }

    public boolean isMarkedForReattempt() { return markedForReattempt; }
    public void setMarkedForReattempt(boolean markedForReattempt) { this.markedForReattempt = markedForReattempt; }
}

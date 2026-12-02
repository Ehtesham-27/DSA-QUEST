package com.questdsa.dto;

public class ProgressSummaryResponse {

    private long totalQuestions;
    private long completedQuestions;
    private long inProgressQuestions;
    private long notStartedQuestions;
    private long easyCompleted;
    private long mediumCompleted;
    private long hardCompleted;
    private long revisionCount;
    private long reattemptCount;
    private double completionPercentage;

    public ProgressSummaryResponse() {}

    public ProgressSummaryResponse(long totalQuestions, long completedQuestions,
                                   long inProgressQuestions, long notStartedQuestions,
                                   long easyCompleted, long mediumCompleted, long hardCompleted,
                                   long revisionCount, long reattemptCount,
                                   double completionPercentage) {
        this.totalQuestions = totalQuestions;
        this.completedQuestions = completedQuestions;
        this.inProgressQuestions = inProgressQuestions;
        this.notStartedQuestions = notStartedQuestions;
        this.easyCompleted = easyCompleted;
        this.mediumCompleted = mediumCompleted;
        this.hardCompleted = hardCompleted;
        this.revisionCount = revisionCount;
        this.reattemptCount = reattemptCount;
        this.completionPercentage = completionPercentage;
    }

    public long getTotalQuestions() { return totalQuestions; }
    public void setTotalQuestions(long totalQuestions) { this.totalQuestions = totalQuestions; }

    public long getCompletedQuestions() { return completedQuestions; }
    public void setCompletedQuestions(long completedQuestions) { this.completedQuestions = completedQuestions; }

    public long getInProgressQuestions() { return inProgressQuestions; }
    public void setInProgressQuestions(long inProgressQuestions) { this.inProgressQuestions = inProgressQuestions; }

    public long getNotStartedQuestions() { return notStartedQuestions; }
    public void setNotStartedQuestions(long notStartedQuestions) { this.notStartedQuestions = notStartedQuestions; }

    public long getEasyCompleted() { return easyCompleted; }
    public void setEasyCompleted(long easyCompleted) { this.easyCompleted = easyCompleted; }

    public long getMediumCompleted() { return mediumCompleted; }
    public void setMediumCompleted(long mediumCompleted) { this.mediumCompleted = mediumCompleted; }

    public long getHardCompleted() { return hardCompleted; }
    public void setHardCompleted(long hardCompleted) { this.hardCompleted = hardCompleted; }

    public long getRevisionCount() { return revisionCount; }
    public void setRevisionCount(long revisionCount) { this.revisionCount = revisionCount; }

    public long getReattemptCount() { return reattemptCount; }
    public void setReattemptCount(long reattemptCount) { this.reattemptCount = reattemptCount; }

    public double getCompletionPercentage() { return completionPercentage; }
    public void setCompletionPercentage(double completionPercentage) { this.completionPercentage = completionPercentage; }
}

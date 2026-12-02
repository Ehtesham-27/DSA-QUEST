package com.questdsa.execution;

public class ExecutionRequest {

    private String language;
    private String sourceCode;
    private String stdin;
    private String expectedOutput;
    private int timeLimitMs = 2000;
    private int memoryLimitMb = 256;
    private boolean hidden = false;
    private String problemSlug;

    public ExecutionRequest() {}

    public ExecutionRequest(String language, String sourceCode, String stdin, String expectedOutput,
                            int timeLimitMs, int memoryLimitMb, boolean hidden, String problemSlug) {
        this.language = language;
        this.sourceCode = sourceCode;
        this.stdin = stdin;
        this.expectedOutput = expectedOutput;
        this.timeLimitMs = timeLimitMs;
        this.memoryLimitMb = memoryLimitMb;
        this.hidden = hidden;
        this.problemSlug = problemSlug;
    }

    public String getLanguage() { return language; }
    public void setLanguage(String language) { this.language = language; }

    public String getSourceCode() { return sourceCode; }
    public void setSourceCode(String sourceCode) { this.sourceCode = sourceCode; }

    public String getStdin() { return stdin; }
    public void setStdin(String stdin) { this.stdin = stdin; }

    public String getExpectedOutput() { return expectedOutput; }
    public void setExpectedOutput(String expectedOutput) { this.expectedOutput = expectedOutput; }

    public int getTimeLimitMs() { return timeLimitMs; }
    public void setTimeLimitMs(int timeLimitMs) { this.timeLimitMs = timeLimitMs; }

    public int getMemoryLimitMb() { return memoryLimitMb; }
    public void setMemoryLimitMb(int memoryLimitMb) { this.memoryLimitMb = memoryLimitMb; }

    public boolean isHidden() { return hidden; }
    public void setHidden(boolean hidden) { this.hidden = hidden; }

    public String getProblemSlug() { return problemSlug; }
    public void setProblemSlug(String problemSlug) { this.problemSlug = problemSlug; }
}

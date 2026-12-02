package com.questdsa.execution;

import com.questdsa.entity.battle.BattleVerdict;

public class ExecutionResult {

    private String token;
    private BattleVerdict verdict;
    private int runtimeMs;
    private int memoryKb;
    private String stdout;
    private String stderr;
    private String compileOutput;
    private Integer statusId;

    public ExecutionResult() {}

    public ExecutionResult(BattleVerdict verdict, int runtimeMs, int memoryKb, String stdout, String stderr) {
        this.verdict = verdict;
        this.runtimeMs = runtimeMs;
        this.memoryKb = memoryKb;
        this.stdout = stdout;
        this.stderr = stderr;
    }

    public static ExecutionResult accepted(int runtimeMs, int memoryKb, String stdout) {
        ExecutionResult res = new ExecutionResult(BattleVerdict.ACCEPTED, runtimeMs, memoryKb, stdout, null);
        res.setStatusId(3);
        return res;
    }

    public static ExecutionResult wrongAnswer(int runtimeMs, int memoryKb, String stdout, String expected) {
        ExecutionResult res = new ExecutionResult(BattleVerdict.WRONG_ANSWER, runtimeMs, memoryKb, stdout, "Expected: " + expected + ", Got: " + stdout);
        res.setStatusId(4);
        return res;
    }

    public static ExecutionResult compilationError(String compileOutput) {
        ExecutionResult res = new ExecutionResult(BattleVerdict.COMPILATION_ERROR, 0, 0, null, compileOutput);
        res.setCompileOutput(compileOutput);
        res.setStatusId(6);
        return res;
    }

    public static ExecutionResult runtimeError(String stderr) {
        ExecutionResult res = new ExecutionResult(BattleVerdict.RUNTIME_ERROR, 0, 0, null, stderr);
        res.setStatusId(11);
        return res;
    }

    public static ExecutionResult timeLimitExceeded(int timeLimitMs) {
        ExecutionResult res = new ExecutionResult(BattleVerdict.TIME_LIMIT_EXCEEDED, timeLimitMs, 0, null, "Time limit exceeded");
        res.setStatusId(5);
        return res;
    }

    public static ExecutionResult internalError(String message) {
        ExecutionResult res = new ExecutionResult(BattleVerdict.INTERNAL_ERROR, 0, 0, null, message);
        res.setStatusId(13);
        return res;
    }

    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }

    public BattleVerdict getVerdict() { return verdict; }
    public void setVerdict(BattleVerdict verdict) { this.verdict = verdict; }

    public int getRuntimeMs() { return runtimeMs; }
    public void setRuntimeMs(int runtimeMs) { this.runtimeMs = runtimeMs; }

    public int getMemoryKb() { return memoryKb; }
    public void setMemoryKb(int memoryKb) { this.memoryKb = memoryKb; }

    public String getStdout() { return stdout; }
    public void setStdout(String stdout) { this.stdout = stdout; }

    public String getStderr() { return stderr; }
    public void setStderr(String stderr) { this.stderr = stderr; }

    public String getCompileOutput() { return compileOutput; }
    public void setCompileOutput(String compileOutput) { this.compileOutput = compileOutput; }

    public Integer getStatusId() { return statusId; }
    public void setStatusId(Integer statusId) { this.statusId = statusId; }
}

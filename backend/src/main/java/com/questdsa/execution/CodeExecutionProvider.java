package com.questdsa.execution;

public interface CodeExecutionProvider {

    ExecutionResult execute(ExecutionRequest request);

    boolean isAvailable();

    String getProviderName();
}

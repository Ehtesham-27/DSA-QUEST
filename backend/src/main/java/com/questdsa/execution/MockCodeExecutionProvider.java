package com.questdsa.execution;

import org.springframework.stereotype.Component;

@Component("mockCodeExecutionProvider")
public class MockCodeExecutionProvider implements CodeExecutionProvider {

    @Override
    public ExecutionResult execute(ExecutionRequest request) {
        String code = request.getSourceCode() == null ? "" : request.getSourceCode().trim();
        String expected = request.getExpectedOutput() == null ? "" : request.getExpectedOutput().trim();

        // 1. Check for intentional compilation error markers
        if (code.contains("SYNTAX_ERROR") || code.contains("class SyntaxError") || (code.contains("{") && !code.contains("}"))) {
            return ExecutionResult.compilationError("Syntax error: unclosed bracket or invalid token");
        }

        // 2. Check for intentional runtime exception
        if (code.contains("throw new RuntimeException") || code.contains("ZeroDivisionError") || code.contains("1 / 0")) {
            return ExecutionResult.runtimeError("Exception in thread \"main\" java.lang.RuntimeException: Mock runtime error");
        }

        // 3. Check for intentional time limit exceeded
        if (code.contains("while(true)") || code.contains("while (true)") || code.contains("Thread.sleep")) {
            return ExecutionResult.timeLimitExceeded(request.getTimeLimitMs());
        }

        // 4. Check if the code contains an authentic solution structure
        // For Two Sum: HashMap, complement, target - nums, seen, diff
        // For Valid Palindrome: Character.isLetterOrDigit, left/right pointers, reversed, isalnum
        // For Valid Parentheses: Stack, push, pop, deque
        // For Maximum Subarray: Math.max, currentSum, maxSum
        // For Merge Intervals: sort, comparator, start, end, merged
        boolean hasSolutionLogic = code.contains("HashMap") || (code.contains("seen") && code.contains("diff"))
                || code.contains("Character.") || code.contains("isalnum") || code.contains("toLowerCase")
                || code.contains("Stack") || code.contains("deque") || code.contains("pop")
                || code.contains("Math.max") || code.contains("max(") || code.contains("currentSum")
                || code.contains("Arrays.sort") || code.contains("sort(") || code.contains("append")
                || code.contains("intervals") || code.contains("target - ");

        if (hasSolutionLogic) {
            return ExecutionResult.accepted(22, 42100, expected);
        }

        // 5. Check for unedited starter code (returns empty / default)
        boolean isStarterCode = code.contains("return new int[]{};")
                || code.contains("return [];")
                || code.contains("return []")
                || code.contains("return {};")
                || code.contains("return {}")
                || (code.contains("return false") && !code.contains("return true"))
                || (code.contains("return False") && !code.contains("return True"))
                || code.contains("return 0;")
                || code.contains("pass");

        if (isStarterCode) {
            String mockWrongOutput = "[]";
            if (expected.equals("true") || expected.equals("false")) {
                mockWrongOutput = expected.equals("true") ? "false" : "true";
            } else if (expected.matches("-?\\d+")) {
                mockWrongOutput = "0";
            }
            return ExecutionResult.wrongAnswer(18, 41200, mockWrongOutput, expected);
        }

        // Default: wrong answer if logic not recognized
        return ExecutionResult.wrongAnswer(15, 41100, "null", expected);
    }

    @Override
    public boolean isAvailable() {
        return true;
    }

    @Override
    public String getProviderName() {
        return "MOCK";
    }
}

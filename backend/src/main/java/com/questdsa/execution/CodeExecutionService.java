package com.questdsa.execution;

import com.questdsa.entity.battle.BattleSubmission;
import com.questdsa.entity.battle.BattleSubmissionCaseResult;
import com.questdsa.entity.battle.BattleTestCase;
import com.questdsa.entity.battle.BattleVerdict;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class CodeExecutionService {

    private static final Logger log = LoggerFactory.getLogger(CodeExecutionService.class);

    private final CodeExecutionProvider mockProvider;
    private final CodeExecutionProvider judge0Provider;

    @Value("${questdsa.execution.provider:mock}")
    private String preferredProvider;

    @Value("${questdsa.execution.max-source-length:65536}")
    private int maxSourceLength;

    @Autowired
    public CodeExecutionService(
            @Qualifier("mockCodeExecutionProvider") CodeExecutionProvider mockProvider,
            @Qualifier("judge0CodeExecutionProvider") CodeExecutionProvider judge0Provider) {
        this.mockProvider = mockProvider;
        this.judge0Provider = judge0Provider;
    }

    public CodeExecutionProvider getActiveProvider() {
        if ("judge0".equalsIgnoreCase(preferredProvider) && judge0Provider.isAvailable()) {
            return judge0Provider;
        }
        return mockProvider;
    }

    public void validateSourceCode(String sourceCode) {
        if (sourceCode == null || sourceCode.trim().isEmpty()) {
            throw new IllegalArgumentException("Source code cannot be empty");
        }
        if (sourceCode.length() > maxSourceLength) {
            throw new IllegalArgumentException("Source code exceeds maximum allowed length of " + maxSourceLength + " characters");
        }
    }

    public static class BatchExecutionOutcome {
        private BattleVerdict overallVerdict;
        private int passedCount;
        private int totalCount;
        private int totalRuntimeMs;
        private int maxMemoryKb;
        private String errorMessage;
        private List<BattleSubmissionCaseResult> caseResults = new ArrayList<>();

        public BattleVerdict getOverallVerdict() { return overallVerdict; }
        public void setOverallVerdict(BattleVerdict overallVerdict) { this.overallVerdict = overallVerdict; }

        public int getPassedCount() { return passedCount; }
        public void setPassedCount(int passedCount) { this.passedCount = passedCount; }

        public int getTotalCount() { return totalCount; }
        public void setTotalCount(int totalCount) { this.totalCount = totalCount; }

        public int getTotalRuntimeMs() { return totalRuntimeMs; }
        public void setTotalRuntimeMs(int totalRuntimeMs) { this.totalRuntimeMs = totalRuntimeMs; }

        public int getMaxMemoryKb() { return maxMemoryKb; }
        public void setMaxMemoryKb(int maxMemoryKb) { this.maxMemoryKb = maxMemoryKb; }

        public String getErrorMessage() { return errorMessage; }
        public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }

        public List<BattleSubmissionCaseResult> getCaseResults() { return caseResults; }
        public void setCaseResults(List<BattleSubmissionCaseResult> caseResults) { this.caseResults = caseResults; }
    }

    public BatchExecutionOutcome executeSubmission(BattleSubmission submission, List<BattleTestCase> testCases,
                                                  int timeLimitMs, int memoryLimitMb, String problemSlug) {
        validateSourceCode(submission.getSourceCode());
        CodeExecutionProvider provider = getActiveProvider();
        log.info("Executing submission {} using provider {}", submission.getId(), provider.getProviderName());

        BatchExecutionOutcome outcome = new BatchExecutionOutcome();
        outcome.setTotalCount(testCases.size());

        int passed = 0;
        int totalRuntime = 0;
        int maxMemory = 0;
        BattleVerdict firstFailureVerdict = null;
        String firstFailureMessage = null;

        for (BattleTestCase tc : testCases) {
            ExecutionRequest request = new ExecutionRequest(
                    submission.getLanguage(),
                    submission.getSourceCode(),
                    tc.getInputData(),
                    tc.getExpectedOutput(),
                    timeLimitMs,
                    memoryLimitMb,
                    tc.isHidden(),
                    problemSlug
            );

            ExecutionResult result = provider.execute(request);
            BattleSubmissionCaseResult caseResult = new BattleSubmissionCaseResult();
            caseResult.setSubmission(submission);
            caseResult.setTestCase(tc);
            caseResult.setVerdict(result.getVerdict());
            caseResult.setRuntimeMs(result.getRuntimeMs());
            caseResult.setMemoryKb(result.getMemoryKb());

            totalRuntime += result.getRuntimeMs();
            maxMemory = Math.max(maxMemory, result.getMemoryKb());

            if (result.getVerdict() == BattleVerdict.ACCEPTED) {
                passed++;
            } else {
                if (firstFailureVerdict == null) {
                    firstFailureVerdict = result.getVerdict();
                    // If test case is hidden, never reveal raw expected or actual output!
                    if (tc.isHidden()) {
                        firstFailureMessage = "Failed on hidden test case.";
                    } else {
                        firstFailureMessage = result.getStderr() != null && !result.getStderr().isEmpty()
                                ? result.getStderr()
                                : (result.getCompileOutput() != null ? result.getCompileOutput() : "Wrong Answer on test case " + tc.getTestOrder());
                    }
                }
                caseResult.setErrorMessage(tc.isHidden() ? "Hidden test case" : result.getStderr());
            }

            outcome.getCaseResults().add(caseResult);

            // If compilation error occurred, abort remaining test cases immediately
            if (result.getVerdict() == BattleVerdict.COMPILATION_ERROR) {
                break;
            }
        }

        outcome.setPassedCount(passed);
        outcome.setTotalRuntimeMs(totalRuntime);
        outcome.setMaxMemoryKb(maxMemory);

        if (passed == testCases.size() && testCases.size() > 0) {
            outcome.setOverallVerdict(BattleVerdict.ACCEPTED);
            outcome.setErrorMessage(null);
        } else if (firstFailureVerdict != null) {
            outcome.setOverallVerdict(firstFailureVerdict);
            outcome.setErrorMessage(firstFailureMessage);
        } else {
            outcome.setOverallVerdict(BattleVerdict.WRONG_ANSWER);
            outcome.setErrorMessage("Submission failed verification");
        }

        return outcome;
    }
}

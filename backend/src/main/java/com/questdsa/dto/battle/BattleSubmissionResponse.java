package com.questdsa.dto.battle;

import com.questdsa.entity.battle.BattleSubmission;
import com.questdsa.entity.battle.BattleSubmissionCaseResult;
import com.questdsa.entity.battle.BattleVerdict;
import com.questdsa.entity.battle.SubmissionStatus;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public record BattleSubmissionResponse(
        Long id,
        String language,
        SubmissionStatus status,
        BattleVerdict verdict,
        int runtimeMs,
        int memoryKb,
        int passedTestCases,
        int totalTestCases,
        String errorMessage,
        Instant submittedAt,
        List<CaseResultDto> caseResults
) {
    public record CaseResultDto(
            Long testCaseId,
            BattleVerdict verdict,
            int runtimeMs,
            int memoryKb,
            String errorMessage,
            boolean isHidden
    ) {}

    public static BattleSubmissionResponse fromEntity(BattleSubmission sub) {
        List<CaseResultDto> cases = new ArrayList<>();
        if (sub.getCaseResults() != null) {
            for (BattleSubmissionCaseResult cr : sub.getCaseResults()) {
                boolean hidden = cr.getTestCase() != null && cr.getTestCase().isHidden();
                cases.add(new CaseResultDto(
                        cr.getTestCase() != null ? cr.getTestCase().getId() : 0L,
                        cr.getVerdict(),
                        cr.getRuntimeMs(),
                        cr.getMemoryKb(),
                        hidden ? (cr.getVerdict() == BattleVerdict.ACCEPTED ? null : "Hidden test case failed") : cr.getErrorMessage(),
                        hidden
                ));
            }
        }

        return new BattleSubmissionResponse(
                sub.getId(),
                sub.getLanguage(),
                sub.getStatus(),
                sub.getVerdict(),
                sub.getRuntimeMs(),
                sub.getMemoryKb(),
                sub.getPassedTestCases(),
                sub.getTotalTestCases(),
                sub.getErrorMessage(),
                sub.getSubmittedAt(),
                cases
        );
    }
}

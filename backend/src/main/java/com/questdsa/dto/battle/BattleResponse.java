package com.questdsa.dto.battle;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.questdsa.entity.battle.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public record BattleResponse(
        Long id,
        String battleCode,
        BattleMode mode,
        BattleVisibility visibility,
        BattleStatus status,
        String language,
        BattleDifficulty difficulty,
        int durationSeconds,
        Instant startTime,
        Instant endTime,
        long remainingSeconds,
        BattleProblemDto problem,
        List<BattleTestCaseDto> publicTestCases,
        List<BattleParticipantDto> participants,
        UserInfo winner,
        boolean isDraw,
        UserInfo createdBy,
        Instant createdAt
) {
    public record UserInfo(Long id, String username, String fullName, String avatar) {}

    public record BattleTestCaseDto(
            Long id,
            String inputData,
            String expectedOutput,
            int testOrder,
            String explanation
    ) {}

    public record BattleProblemDto(
            Long id,
            String slug,
            String title,
            BattleDifficulty difficulty,
            String topic,
            String description,
            String constraints,
            String examplesJson,
            String starterCode,
            int timeLimitMs,
            int memoryLimitMb
    ) {}

    public record BattleParticipantDto(
            Long id,
            Long userId,
            String username,
            String fullName,
            String avatar,
            ParticipantRole role,
            ParticipantStatus status,
            int score,
            int passedTestCases,
            int totalTestCases,
            int ratingDelta,
            int xpAwarded,
            Instant finishTime
    ) {}

    private static final ObjectMapper mapper = new ObjectMapper();

    public static BattleResponse fromEntity(Battle battle, List<BattleTestCase> publicTestCases) {
        long remaining = 0;
        if (battle.getStatus() == BattleStatus.IN_PROGRESS && battle.getEndTime() != null) {
            remaining = Math.max(0, battle.getEndTime().getEpochSecond() - Instant.now().getEpochSecond());
        }

        // Extract starter code for language
        String starterCode = "";
        BattleProblemDto probDto = null;
        try {
            BattleProblemVersion version = battle.getProblemVersion();
            if (version != null && version.getStarterCodeJson() != null) {
                try {
                    JsonNode starterNode = mapper.readTree(version.getStarterCodeJson());
                    if (starterNode.has(battle.getLanguage().toLowerCase())) {
                        starterCode = starterNode.get(battle.getLanguage().toLowerCase()).asText();
                    }
                } catch (Exception ignored) {}
            }

            BattleProblem prob = version != null ? version.getProblem() : null;
            if (prob != null) {
                probDto = new BattleProblemDto(
                        prob.getId(),
                        prob.getSlug(),
                        prob.getTitle(),
                        prob.getDifficulty(),
                        prob.getTopic(),
                        prob.getDescription(),
                        prob.getConstraints(),
                        prob.getExamplesJson(),
                        starterCode,
                        version.getTimeLimitMs(),
                        version.getMemoryLimitMb()
                );
            }
        } catch (Exception ignored) {}

        List<BattleTestCaseDto> tcDtos = new ArrayList<>();
        if (publicTestCases != null) {
            for (BattleTestCase tc : publicTestCases) {
                if (!tc.isHidden()) {
                    tcDtos.add(new BattleTestCaseDto(
                            tc.getId(),
                            tc.getInputData(),
                            tc.getExpectedOutput(),
                            tc.getTestOrder(),
                            tc.getExplanation()
                    ));
                }
            }
        }

        List<BattleParticipantDto> participantDtos = new ArrayList<>();
        try {
            if (battle.getParticipants() != null) {
                for (BattleParticipant p : battle.getParticipants()) {
                    participantDtos.add(new BattleParticipantDto(
                            p.getId(),
                            p.getUser().getId(),
                            p.getUser().getUsername(),
                            p.getUser().getFullName(),
                            p.getUser().getAvatar(),
                            p.getRole(),
                            p.getStatus(),
                            p.getScore(),
                            p.getPassedTestCases(),
                            p.getTotalTestCases(),
                            p.getRatingDelta(),
                            p.getXpAwarded(),
                            p.getFinishTime()
                    ));
                }
            }
        } catch (Exception ignored) {}

        UserInfo winnerInfo = null;
        try {
            if (battle.getWinner() != null) {
                winnerInfo = new UserInfo(battle.getWinner().getId(), battle.getWinner().getUsername(), battle.getWinner().getFullName(), battle.getWinner().getAvatar());
            }
        } catch (Exception ignored) {}

        UserInfo creatorInfo = null;
        try {
            if (battle.getCreatedBy() != null) {
                creatorInfo = new UserInfo(battle.getCreatedBy().getId(), battle.getCreatedBy().getUsername(), battle.getCreatedBy().getFullName(), battle.getCreatedBy().getAvatar());
            }
        } catch (Exception ignored) {}

        return new BattleResponse(
                battle.getId(),
                battle.getBattleCode(),
                battle.getMode(),
                battle.getVisibility(),
                battle.getStatus(),
                battle.getLanguage(),
                battle.getDifficulty(),
                battle.getDurationSeconds(),
                battle.getStartTime(),
                battle.getEndTime(),
                remaining,
                probDto,
                tcDtos,
                participantDtos,
                winnerInfo,
                battle.isDraw(),
                creatorInfo,
                battle.getCreatedAt()
        );
    }
}

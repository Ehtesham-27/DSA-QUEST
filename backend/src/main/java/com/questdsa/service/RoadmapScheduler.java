package com.questdsa.service;

import com.questdsa.entity.Question;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.*;

@Component
public class RoadmapScheduler {

    public record ScheduledDay(int dayNumber, LocalDate scheduledDate, List<Question> questions) {}

    /**
     * Deterministically schedules questions across durationDays, preserving topic syllabus
     * progression and difficulty curves while smoothly balancing workload.
     */
    public List<ScheduledDay> generateSchedule(List<Question> eligibleQuestions, int durationDays, LocalDate startDate) {
        if (durationDays < 1) {
            throw new IllegalArgumentException("durationDays must be at least 1");
        }
        if (startDate == null) {
            startDate = LocalDate.now();
        }

        List<ScheduledDay> result = new ArrayList<>();
        if (eligibleQuestions == null || eligibleQuestions.isEmpty()) {
            for (int d = 1; d <= durationDays; d++) {
                result.add(new ScheduledDay(d, startDate.plusDays(d - 1), Collections.emptyList()));
            }
            return result;
        }

        // Sort questions by Topic stepOrder asc, then difficulty asc (Easy -> Medium -> Hard), then ID asc
        List<Question> sorted = new ArrayList<>(eligibleQuestions);
        sorted.sort(Comparator
                .comparing((Question q) -> q.getTopic() != null ? q.getTopic().getStepOrder() : 999)
                .thenComparing((Question q) -> {
                    if (q.getDifficulty() == null) return 2;
                    return switch (q.getDifficulty()) {
                        case Easy -> 1;
                        case Medium -> 2;
                        case Hard -> 3;
                    };
                })
                .thenComparing(Question::getId)
        );

        int totalQ = sorted.size();
        int basePerDay = totalQ / durationDays;
        int remainder = totalQ % durationDays;

        int currentIndex = 0;
        for (int d = 1; d <= durationDays; d++) {
            LocalDate date = startDate.plusDays(d - 1);
            int countForDay = basePerDay + (d <= remainder ? 1 : 0);

            List<Question> dayQuestions = new ArrayList<>();
            for (int i = 0; i < countForDay && currentIndex < totalQ; i++) {
                dayQuestions.add(sorted.get(currentIndex++));
            }
            result.add(new ScheduledDay(d, date, dayQuestions));
        }

        return result;
    }
}

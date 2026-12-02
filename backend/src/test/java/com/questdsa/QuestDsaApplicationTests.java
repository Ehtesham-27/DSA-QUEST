package com.questdsa;

import com.questdsa.entity.Question;
import com.questdsa.entity.Role;
import com.questdsa.entity.Topic;
import com.questdsa.repository.QuestionRepository;
import com.questdsa.repository.RoleRepository;
import com.questdsa.repository.TopicRepository;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class QuestDsaApplicationTests {

    @Autowired
    private Flyway flyway;

    @Autowired
    private TopicRepository topicRepository;

    @Autowired
    private QuestionRepository questionRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    @DisplayName("Verify Spring Context and Flyway Migration Execution")
    void contextLoadsAndFlywayMigrationsSucceed() {
        assertThat(flyway).isNotNull();
        var info = flyway.info();
        assertThat(info.applied()).hasSizeGreaterThanOrEqualTo(4);
    }

    @Test
    @DisplayName("Verify All 28 Roadmap Topics Seeded in Exact Order")
    void verifyTopicsSeeded() {
        List<Topic> topics = topicRepository.findAllByOrderByStepOrderAsc();
        assertThat(topics).hasSize(28);

        assertThat(topics.get(0).getName()).isEqualTo("Arrays");
        assertThat(topics.get(0).getStepOrder()).isEqualTo(1);

        assertThat(topics.get(1).getName()).isEqualTo("Strings");
        assertThat(topics.get(2).getName()).isEqualTo("Sorting");
        assertThat(topics.get(3).getName()).isEqualTo("Binary Search");
        assertThat(topics.get(4).getName()).isEqualTo("Hashing");
        assertThat(topics.get(5).getName()).isEqualTo("Linked List");
        assertThat(topics.get(6).getName()).isEqualTo("Floyd Cycle Detection");
        assertThat(topics.get(7).getName()).isEqualTo("Stack");
        assertThat(topics.get(8).getName()).isEqualTo("Queue");
        assertThat(topics.get(9).getName()).isEqualTo("Recursion");
        assertThat(topics.get(10).getName()).isEqualTo("Divide and Conquer");

        assertThat(topics.get(11).getName()).isEqualTo("Backtracking");
        assertThat(topics.get(11).getStepOrder()).isEqualTo(12);

        // Advanced topics check
        assertThat(topics.get(27).getName()).isEqualTo("Advanced Topics");
        assertThat(topics.get(27).getStepOrder()).isEqualTo(28);
    }

    @Test
    @DisplayName("Verify All 403 Questions Seeded with Correct Metadata and Difficulty Distribution")
    void verifyQuestionsSeeded() {
        List<Question> questions = questionRepository.findAllByOrderByIdAsc();
        assertThat(questions).hasSize(403);

        // First question
        Question q1 = questions.get(0);
        assertThat(q1.getId()).isEqualTo(1);
        assertThat(q1.getProblem()).isEqualTo("Move Zeroes");
        assertThat(q1.getDifficulty()).isEqualTo(Question.Difficulty.Easy);
        assertThat(q1.getTopic().getName()).isEqualTo("Arrays");
        assertThat(q1.getLink()).contains("move-zeroes");

        // Sudoku Solver
        Question q180 = questions.get(179);
        assertThat(q180.getId()).isEqualTo(180);
        assertThat(q180.getProblem()).isEqualTo("Sudoku Solver");
        assertThat(q180.getDifficulty()).isEqualTo(Question.Difficulty.Hard);
        assertThat(q180.getTopic().getName()).isEqualTo("Backtracking");

        // Last question
        Question q403 = questions.get(402);
        assertThat(q403.getId()).isEqualTo(403);
        assertThat(q403.getTopic().getName()).isEqualTo("Advanced Topics");

        // Difficulty counts across all 403: 93 Easy, 254 Medium, 56 Hard
        long easyCount = questions.stream().filter(q -> q.getDifficulty() == Question.Difficulty.Easy).count();
        long mediumCount = questions.stream().filter(q -> q.getDifficulty() == Question.Difficulty.Medium).count();
        long hardCount = questions.stream().filter(q -> q.getDifficulty() == Question.Difficulty.Hard).count();

        assertThat(easyCount).isEqualTo(93);
        assertThat(mediumCount).isEqualTo(254);
        assertThat(hardCount).isEqualTo(56);
    }

    @Test
    @DisplayName("Verify 29 Core Algorithmic Patterns Seeded")
    void verifyPatternsSeeded() {
        Integer patternCount = jdbcTemplate.queryForObject("SELECT count(*) FROM patterns", Integer.class);
        assertThat(patternCount).isEqualTo(29);
    }

    @Test
    @DisplayName("Verify 30 Challenge Days and 180 Day Question Assignments Seeded")
    void verifyChallengeDaysAndAssignmentsSeeded() {
        Integer dayCount = jdbcTemplate.queryForObject("SELECT count(*) FROM challenge_days", Integer.class);
        assertThat(dayCount).isEqualTo(30);

        Integer assignmentCount = jdbcTemplate.queryForObject("SELECT count(*) FROM challenge_day_questions", Integer.class);
        assertThat(assignmentCount).isEqualTo(180);

        // Verify each day has exactly 6 questions
        List<Integer> countsPerDay = jdbcTemplate.queryForList(
            "SELECT count(*) FROM challenge_day_questions GROUP BY day_number ORDER BY day_number",
            Integer.class
        );
        assertThat(countsPerDay).hasSize(30);
        assertThat(countsPerDay).allMatch(count -> count == 6);
    }

    @Test
    @DisplayName("Verify 9 Gamified Achievements Seeded")
    void verifyAchievementsSeeded() {
        Integer achievementCount = jdbcTemplate.queryForObject("SELECT count(*) FROM achievements", Integer.class);
        assertThat(achievementCount).isEqualTo(9);

        String firstBloodName = jdbcTemplate.queryForObject(
            "SELECT name FROM achievements WHERE id = 'first-blood'",
            String.class
        );
        assertThat(firstBloodName).isEqualTo("First Blood");

        String dsaMasterName = jdbcTemplate.queryForObject(
            "SELECT name FROM achievements WHERE id = 'dsa-master'",
            String.class
        );
        assertThat(dsaMasterName).isEqualTo("DSA Master");
    }

    @Test
    @DisplayName("Verify Roles Seeded")
    void verifyRolesSeeded() {
        Optional<Role> userRole = roleRepository.findByName("ROLE_USER");
        assertThat(userRole).isPresent();

        Optional<Role> adminRole = roleRepository.findByName("ROLE_ADMIN");
        assertThat(adminRole).isPresent();
    }
}

-- =============================================================================
-- Flyway Migration: V8__code_battles_schema_and_catalog.sql
-- QUESTDSA Code Battles: Competitive Coding, Matchmaking, Problem Catalog & Judging
-- =============================================================================

-- 1. Extend xp_transactions type enum to include 'battle'
ALTER TABLE xp_transactions MODIFY COLUMN type ENUM('question', 'daily-bonus', 'streak-bonus', 'milestone', 'achievement', 'battle') NOT NULL;

-- 2. Battle Problems Catalog
CREATE TABLE battle_problems (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    slug VARCHAR(100) NOT NULL UNIQUE,
    title VARCHAR(150) NOT NULL,
    difficulty ENUM('EASY', 'MEDIUM', 'HARD') NOT NULL,
    topic VARCHAR(100) NOT NULL,
    description TEXT NOT NULL,
    constraints TEXT NULL,
    examples_json TEXT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_bp_diff_topic (difficulty, topic)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 3. Battle Problem Versions (Starter Code & Harnesses per language)
CREATE TABLE battle_problem_versions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    problem_id BIGINT NOT NULL,
    version INT NOT NULL DEFAULT 1,
    time_limit_ms INT NOT NULL DEFAULT 2000,
    memory_limit_mb INT NOT NULL DEFAULT 256,
    starter_code_json MEDIUMTEXT NOT NULL,
    harness_code_json MEDIUMTEXT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_bpv_problem FOREIGN KEY (problem_id) REFERENCES battle_problems(id) ON DELETE CASCADE,
    CONSTRAINT uk_bpv_prob_ver UNIQUE (problem_id, version)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 4. Battle Test Cases (Visible & Hidden)
CREATE TABLE battle_test_cases (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    version_id BIGINT NOT NULL,
    input_data TEXT NOT NULL,
    expected_output TEXT NOT NULL,
    is_hidden BOOLEAN NOT NULL DEFAULT FALSE,
    test_order INT NOT NULL DEFAULT 1,
    explanation VARCHAR(255) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_btc_version FOREIGN KEY (version_id) REFERENCES battle_problem_versions(id) ON DELETE CASCADE,
    INDEX idx_btc_version_hidden (version_id, is_hidden)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 5. Battles (Core Match Record)
CREATE TABLE battles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    battle_code VARCHAR(36) NOT NULL UNIQUE,
    mode ENUM('FRIEND', 'MATCHMAKING') NOT NULL,
    visibility ENUM('PRIVATE', 'PUBLIC') NOT NULL,
    status ENUM('WAITING_FOR_OPPONENT', 'READY', 'IN_PROGRESS', 'JUDGING', 'COMPLETED', 'CANCELLED', 'ABANDONED') NOT NULL DEFAULT 'WAITING_FOR_OPPONENT',
    problem_version_id BIGINT NOT NULL,
    language VARCHAR(30) NOT NULL,
    difficulty ENUM('EASY', 'MEDIUM', 'HARD') NOT NULL,
    duration_seconds INT NOT NULL DEFAULT 900,
    start_time TIMESTAMP NULL,
    end_time TIMESTAMP NULL,
    winner_id BIGINT NULL,
    is_draw BOOLEAN NOT NULL DEFAULT FALSE,
    created_by_id BIGINT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_b_version FOREIGN KEY (problem_version_id) REFERENCES battle_problem_versions(id),
    CONSTRAINT fk_b_winner FOREIGN KEY (winner_id) REFERENCES users(id) ON DELETE SET NULL,
    CONSTRAINT fk_b_creator FOREIGN KEY (created_by_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_b_status (status),
    INDEX idx_b_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 6. Battle Participants
CREATE TABLE battle_participants (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    battle_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    role ENUM('CREATOR', 'OPPONENT') NOT NULL,
    status ENUM('JOINED', 'READY', 'IN_PROGRESS', 'SUBMITTED', 'FORFEITED', 'ABANDONED') NOT NULL DEFAULT 'JOINED',
    score INT NOT NULL DEFAULT 0,
    passed_test_cases INT NOT NULL DEFAULT 0,
    total_test_cases INT NOT NULL DEFAULT 0,
    finish_time TIMESTAMP NULL,
    rating_delta INT NOT NULL DEFAULT 0,
    xp_awarded INT NOT NULL DEFAULT 0,
    joined_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_bp_battle FOREIGN KEY (battle_id) REFERENCES battles(id) ON DELETE CASCADE,
    CONSTRAINT fk_bp_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT uk_bp_battle_user UNIQUE (battle_id, user_id),
    INDEX idx_bp_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 7. Battle Invitations (Friend Challenges)
CREATE TABLE battle_invitations (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    battle_id BIGINT NOT NULL,
    inviter_id BIGINT NOT NULL,
    invitee_id BIGINT NOT NULL,
    status ENUM('PENDING', 'ACCEPTED', 'DECLINED', 'EXPIRED', 'CANCELLED') NOT NULL DEFAULT 'PENDING',
    expires_at TIMESTAMP NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    responded_at TIMESTAMP NULL,
    CONSTRAINT fk_bi_battle FOREIGN KEY (battle_id) REFERENCES battles(id) ON DELETE CASCADE,
    CONSTRAINT fk_bi_inviter FOREIGN KEY (inviter_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_bi_invitee FOREIGN KEY (invitee_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_bi_invitee_status (invitee_id, status),
    INDEX idx_bi_inviter_status (inviter_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 8. Battle Queue Entries (Matchmaking Pool)
CREATE TABLE battle_queue_entries (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    language VARCHAR(30) NOT NULL,
    difficulty ENUM('EASY', 'MEDIUM', 'HARD') NOT NULL,
    duration_seconds INT NOT NULL DEFAULT 900,
    rating INT NOT NULL DEFAULT 1200,
    status ENUM('QUEUED', 'MATCHED', 'CANCELLED', 'EXPIRED') NOT NULL DEFAULT 'QUEUED',
    matched_battle_id BIGINT NULL,
    expires_at TIMESTAMP NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_bqe_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_bqe_battle FOREIGN KEY (matched_battle_id) REFERENCES battles(id) ON DELETE SET NULL,
    INDEX idx_bqe_status_lang (status, language, difficulty),
    INDEX idx_bqe_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 9. Battle Submissions
CREATE TABLE battle_submissions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    battle_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    language VARCHAR(30) NOT NULL,
    source_code MEDIUMTEXT NOT NULL,
    status ENUM('QUEUED', 'COMPILING', 'RUNNING', 'COMPLETED', 'FAILED') NOT NULL DEFAULT 'QUEUED',
    verdict ENUM('QUEUED', 'COMPILING', 'RUNNING', 'ACCEPTED', 'WRONG_ANSWER', 'PARTIAL', 'COMPILATION_ERROR', 'RUNTIME_ERROR', 'TIME_LIMIT_EXCEEDED', 'MEMORY_LIMIT_EXCEEDED', 'OUTPUT_LIMIT_EXCEEDED', 'INTERNAL_ERROR', 'CANCELLED') NOT NULL DEFAULT 'QUEUED',
    runtime_ms INT NOT NULL DEFAULT 0,
    memory_kb INT NOT NULL DEFAULT 0,
    passed_test_cases INT NOT NULL DEFAULT 0,
    total_test_cases INT NOT NULL DEFAULT 0,
    error_message TEXT NULL,
    provider_token VARCHAR(100) NULL,
    submitted_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    judged_at TIMESTAMP NULL,
    CONSTRAINT fk_bs_battle FOREIGN KEY (battle_id) REFERENCES battles(id) ON DELETE CASCADE,
    CONSTRAINT fk_bs_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_bs_battle_user (battle_id, user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 10. Battle Submission Case Results
CREATE TABLE battle_submission_case_results (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    submission_id BIGINT NOT NULL,
    test_case_id BIGINT NOT NULL,
    verdict ENUM('ACCEPTED', 'WRONG_ANSWER', 'COMPILATION_ERROR', 'RUNTIME_ERROR', 'TIME_LIMIT_EXCEEDED', 'MEMORY_LIMIT_EXCEEDED', 'INTERNAL_ERROR') NOT NULL,
    runtime_ms INT NOT NULL DEFAULT 0,
    memory_kb INT NOT NULL DEFAULT 0,
    error_message VARCHAR(500) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_bscr_submission FOREIGN KEY (submission_id) REFERENCES battle_submissions(id) ON DELETE CASCADE,
    CONSTRAINT fk_bscr_testcase FOREIGN KEY (test_case_id) REFERENCES battle_test_cases(id) ON DELETE CASCADE,
    INDEX idx_bscr_submission (submission_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 11. Battle User Ratings (Elo & Match Statistics)
CREATE TABLE battle_user_ratings (
    user_id BIGINT PRIMARY KEY,
    rating INT NOT NULL DEFAULT 1200,
    wins INT NOT NULL DEFAULT 0,
    losses INT NOT NULL DEFAULT 0,
    draws INT NOT NULL DEFAULT 0,
    peak_rating INT NOT NULL DEFAULT 1200,
    win_streak INT NOT NULL DEFAULT 0,
    highest_win_streak INT NOT NULL DEFAULT 0,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_bur_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_bur_rating (rating DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 12. Battle Rating History
CREATE TABLE battle_rating_history (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    battle_id BIGINT NOT NULL,
    old_rating INT NOT NULL,
    new_rating INT NOT NULL,
    delta INT NOT NULL,
    recorded_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_brh_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_brh_battle FOREIGN KEY (battle_id) REFERENCES battles(id) ON DELETE CASCADE,
    INDEX idx_brh_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 13. Battle Rewards (XP Idempotency)
CREATE TABLE battle_rewards (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    battle_id BIGINT NOT NULL,
    xp_amount INT NOT NULL,
    reward_type VARCHAR(50) NOT NULL,
    idempotency_key VARCHAR(100) NOT NULL UNIQUE,
    awarded_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_br_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_br_battle FOREIGN KEY (battle_id) REFERENCES battles(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =============================================================================
-- SEED INITIAL BATTLE PROBLEMS, VERSIONS & TEST CASES
-- =============================================================================

-- Problem 1: Two Sum
INSERT INTO battle_problems (id, slug, title, difficulty, topic, description, constraints, examples_json, is_active)
VALUES (1, 'two-sum', 'Two Sum', 'EASY', 'Arrays & Hashing',
'Given an array of integers nums and an integer target, return indices of the two numbers such that they add up to target.\n\nYou may assume that each input would have exactly one solution, and you may not use the same element twice.\n\nYou can return the answer in any order (indices 0-based).',
'2 <= nums.length <= 10^4\n-10^9 <= nums[i] <= 10^9\n-10^9 <= target <= 10^9\nOnly one valid answer exists.',
'[{"input": "nums = [2,7,11,15], target = 9", "output": "[0,1]"}, {"input": "nums = [3,2,4], target = 6", "output": "[1,2]"}]',
TRUE);

INSERT INTO battle_problem_versions (id, problem_id, version, time_limit_ms, memory_limit_mb, starter_code_json, harness_code_json)
VALUES (1, 1, 1, 2000, 256,
'{"java":"import java.util.*;\\n\\nclass Solution {\\n    public int[] twoSum(int[] nums, int target) {\\n        return new int[]{};\\n    }\\n}","python":"class Solution:\\n    def twoSum(self, nums: list[int], target: int) -> list[int]:\\n        return []\\n","cpp":"#include <vector>\\nusing namespace std;\\n\\nclass Solution {\\npublic:\\n    vector<int> twoSum(vector<int>& nums, int target) {\\n        return {};\\n    }\\n};","javascript":"class Solution {\\n    twoSum(nums, target) {\\n        return [];\\n    }\\n}"}',
'{"java":"","python":"","cpp":"","javascript":""}');

-- Test Cases for Problem 1
INSERT INTO battle_test_cases (version_id, input_data, expected_output, is_hidden, test_order, explanation) VALUES
(1, '{"nums": [2, 7, 11, 15], "target": 9}', '[0, 1]', FALSE, 1, 'Basic example 1'),
(1, '{"nums": [3, 2, 4], "target": 6}', '[1, 2]', FALSE, 2, 'Basic example 2'),
(1, '{"nums": [3, 3], "target": 6}', '[0, 1]', FALSE, 3, 'Duplicate elements'),
(1, '{"nums": [-1, -2, -3, -4, -5], "target": -8}', '[2, 4]', TRUE, 4, 'Negative numbers'),
(1, '{"nums": [0, 4, 3, 0], "target": 0}', '[0, 3]', TRUE, 5, 'Zeros in input'),
(1, '{"nums": [1000000000, 500, 1000000000], "target": 2000000000}', '[0, 2]', TRUE, 6, 'Large integers');

-- Problem 2: Valid Palindrome
INSERT INTO battle_problems (id, slug, title, difficulty, topic, description, constraints, examples_json, is_active)
VALUES (2, 'valid-palindrome', 'Valid Palindrome', 'EASY', 'Two Pointers',
'A phrase is a palindrome if, after converting all uppercase letters into lowercase letters and removing all non-alphanumeric characters, it reads the same forward and backward.\n\nGiven a string s, return true if it is a palindrome, or false otherwise.',
'1 <= s.length <= 2 * 10^5\ns consists only of printable ASCII characters.',
'[{"input": "s = \\"A man, a plan, a canal: Panama\\"", "output": "true"}, {"input": "s = \\"race a car\\"", "output": "false"}]',
TRUE);

INSERT INTO battle_problem_versions (id, problem_id, version, time_limit_ms, memory_limit_mb, starter_code_json, harness_code_json)
VALUES (2, 2, 1, 2000, 256,
'{"java":"class Solution {\\n    public boolean isPalindrome(String s) {\\n        return false;\\n    }\\n}","python":"class Solution:\\n    def isPalindrome(self, s: str) -> bool:\\n        return False\\n","cpp":"#include <string>\\nusing namespace std;\\n\\nclass Solution {\\npublic:\\n    bool isPalindrome(string s) {\\n        return false;\\n    }\\n};","javascript":"class Solution {\\n    isPalindrome(s) {\\n        return false;\\n    }\\n}"}',
'{"java":"","python":"","cpp":"","javascript":""}');

INSERT INTO battle_test_cases (version_id, input_data, expected_output, is_hidden, test_order, explanation) VALUES
(2, '{"s": "A man, a plan, a canal: Panama"}', 'true', FALSE, 1, 'Standard palindrome with punctuation'),
(2, '{"s": "race a car"}', 'false', FALSE, 2, 'Non-palindrome'),
(2, '{"s": " "}', 'true', FALSE, 3, 'Empty after character stripping'),
(2, '{"s": "0P"}', 'false', TRUE, 4, 'Number and character'),
(2, '{"s": "ab_a"}', 'true', TRUE, 5, 'Underscore handling'),
(2, '{"s": "Madam, in Eden, I''m Adam."}', 'true', TRUE, 6, 'Sentence palindrome');

-- Problem 3: Valid Parentheses
INSERT INTO battle_problems (id, slug, title, difficulty, topic, description, constraints, examples_json, is_active)
VALUES (3, 'valid-parentheses', 'Valid Parentheses', 'EASY', 'Stack',
'Given a string s containing just the characters ''('', '')'', ''{'', ''}'', ''['' and '']'', determine if the input string is valid.',
'1 <= s.length <= 10^4\ns consists of parentheses only: ()[]{}.',
'[{"input": "s = \\"()\\"", "output": "true"}, {"input": "s = \\"()[]{}\\"", "output": "true"}]',
TRUE);

INSERT INTO battle_problem_versions (id, problem_id, version, time_limit_ms, memory_limit_mb, starter_code_json, harness_code_json)
VALUES (3, 3, 1, 2000, 256,
'{"java":"import java.util.*;\\n\\nclass Solution {\\n    public boolean isValid(String s) {\\n        return false;\\n    }\\n}","python":"class Solution:\\n    def isValid(self, s: str) -> bool:\\n        return False\\n","cpp":"#include <string>\\n#include <stack>\\nusing namespace std;\\n\\nclass Solution {\\npublic:\\n    bool isValid(string s) {\\n        return false;\\n    }\\n};","javascript":"class Solution {\\n    isValid(s) {\\n        return false;\\n    }\\n}"}',
'{"java":"","python":"","cpp":"","javascript":""}');

INSERT INTO battle_test_cases (version_id, input_data, expected_output, is_hidden, test_order, explanation) VALUES
(3, '{"s": "()"}', 'true', FALSE, 1, 'Single valid pair'),
(3, '{"s": "()[]{}"}', 'true', FALSE, 2, 'Multiple sequential pairs'),
(3, '{"s": "(]"}', 'false', FALSE, 3, 'Mismatched pair'),
(3, '{"s": "([)]"}', 'false', TRUE, 4, 'Interleaved brackets'),
(3, '{"s": "{[]}"}', 'true', TRUE, 5, 'Nested brackets'),
(3, '{"s": "(((((((((())))))))))"}', 'true', TRUE, 6, 'Deeply nested brackets');

-- Problem 4: Maximum Subarray
INSERT INTO battle_problems (id, slug, title, difficulty, topic, description, constraints, examples_json, is_active)
VALUES (4, 'maximum-subarray', 'Maximum Subarray', 'MEDIUM', 'Dynamic Programming',
'Given an integer array nums, find the subarray with the largest sum, and return its sum.',
'1 <= nums.length <= 10^5\n-10^4 <= nums[i] <= 10^4',
'[{"input": "nums = [-2,1,-3,4,-1,2,1,-5,4]", "output": "6"}, {"input": "nums = [1]", "output": "1"}]',
TRUE);

INSERT INTO battle_problem_versions (id, problem_id, version, time_limit_ms, memory_limit_mb, starter_code_json, harness_code_json)
VALUES (4, 4, 1, 2000, 256,
'{"java":"class Solution {\\n    public int maxSubArray(int[] nums) {\\n        return 0;\\n    }\\n}","python":"class Solution:\\n    def maxSubArray(self, nums: list[int]) -> int:\\n        return 0\\n","cpp":"#include <vector>\\nusing namespace std;\\n\\nclass Solution {\\npublic:\\n    int maxSubArray(vector<int>& nums) {\\n        return 0;\\n    }\\n};","javascript":"class Solution {\\n    maxSubArray(nums) {\\n        return 0;\\n    }\\n}"}',
'{"java":"","python":"","cpp":"","javascript":""}');

INSERT INTO battle_test_cases (version_id, input_data, expected_output, is_hidden, test_order, explanation) VALUES
(4, '{"nums": [-2, 1, -3, 4, -1, 2, 1, -5, 4]}', '6', FALSE, 1, 'Standard array with positive & negative numbers'),
(4, '{"nums": [1]}', '1', FALSE, 2, 'Single element'),
(4, '{"nums": [5, 4, -1, 7, 8]}', '23', FALSE, 3, 'Mostly positive values'),
(4, '{"nums": [-1]}', '-1', TRUE, 4, 'Single negative value'),
(4, '{"nums": [-5, -2, -3, -1, -4]}', '-1', TRUE, 5, 'All negative values'),
(4, '{"nums": [-2, -1]}', '-1', TRUE, 6, 'Two negative values');

-- Problem 5: Merge Intervals
INSERT INTO battle_problems (id, slug, title, difficulty, topic, description, constraints, examples_json, is_active)
VALUES (5, 'merge-intervals', 'Merge Intervals', 'MEDIUM', 'Intervals',
'Given an array of intervals where intervals[i] = [start_i, end_i], merge all overlapping intervals, and return an array of non-overlapping intervals.',
'1 <= intervals.length <= 10^4\nintervals[i].length == 2\n0 <= start_i <= end_i <= 10^4',
'[{"input": "intervals = [[1,3],[2,6],[8,10],[15,18]]", "output": "[[1,6],[8,10],[15,18]]"}]',
TRUE);

INSERT INTO battle_problem_versions (id, problem_id, version, time_limit_ms, memory_limit_mb, starter_code_json, harness_code_json)
VALUES (5, 5, 1, 2000, 256,
'{"java":"import java.util.*;\\n\\nclass Solution {\\n    public int[][] merge(int[][] intervals) {\\n        return new int[][]{};\\n    }\\n}","python":"class Solution:\\n    def merge(self, intervals: list[list[int]]) -> list[list[int]]:\\n        return []\\n","cpp":"#include <vector>\\nusing namespace std;\\n\\nclass Solution {\\npublic:\\n    vector<vector<int>> merge(vector<vector<int>>& intervals) {\\n        return {};\\n    }\\n};","javascript":"class Solution {\\n    merge(intervals) {\\n        return [];\\n    }\\n}"}',
'{"java":"","python":"","cpp":"","javascript":""}');

INSERT INTO battle_test_cases (version_id, input_data, expected_output, is_hidden, test_order, explanation) VALUES
(5, '{"intervals": [[1, 3], [2, 6], [8, 10], [15, 18]]}', '[[1, 6], [8, 10], [15, 18]]', FALSE, 1, 'Standard overlapping intervals'),
(5, '{"intervals": [[1, 4], [4, 5]]}', '[[1, 5]]', FALSE, 2, 'Touching endpoint intervals'),
(5, '{"intervals": [[1, 4], [0, 4]]}', '[[0, 4]]', FALSE, 3, 'Unsorted overlapping intervals'),
(5, '{"intervals": [[1, 4], [2, 3]]}', '[[1, 4]]', TRUE, 4, 'Complete subset enclosure'),
(5, '{"intervals": [[1, 10], [2, 3], [4, 5], [6, 7], [8, 9]]}', '[[1, 10]]', TRUE, 5, 'Multiple nested intervals'),
(5, '{"intervals": [[2, 3], [4, 5], [6, 7], [8, 9], [1, 10]]}', '[[1, 10]]', TRUE, 6, 'Multiple nested intervals unsorted');

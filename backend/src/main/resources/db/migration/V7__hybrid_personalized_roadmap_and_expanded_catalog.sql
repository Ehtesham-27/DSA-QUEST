-- =============================================================================
-- Flyway Migration: V7__hybrid_personalized_roadmap_and_expanded_catalog.sql
-- Expands DSA Catalog to 28 Topics, 403 Questions, 29 Patterns
-- Introduces Hybrid Personalized Roadmap Tables
-- =============================================================================

-- 1. Safely add pattern_name column to questions table if not exists
SET @col_exists = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'questions' AND COLUMN_NAME = 'pattern_name');
SET @sql = IF(@col_exists = 0, 'ALTER TABLE questions ADD COLUMN pattern_name VARCHAR(150) NULL;', 'SELECT 1;');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 2. Safely expand topics check constraint to support indefinite topics (1 to N)
SET @chk_exists = (SELECT COUNT(*) FROM information_schema.TABLE_CONSTRAINTS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'topics' AND CONSTRAINT_NAME = 'chk_topic_step');
SET @sql2 = IF(@chk_exists > 0, 'ALTER TABLE topics DROP CHECK chk_topic_step;', 'SELECT 1;');
PREPARE stmt2 FROM @sql2;
EXECUTE stmt2;
DEALLOCATE PREPARE stmt2;
ALTER TABLE topics ADD CONSTRAINT chk_topic_step CHECK (step_order >= 1);

-- 3. Insert Topics 13 to 28 (Topics 1 to 12 were seeded in V2)
INSERT IGNORE INTO topics (id, step_order, name, sections_summary, why_this_order) VALUES
(13, 13, 'Bit Manipulation', 'Bit Basics, XOR & Bit Tricks, Bitmask Problems', 'Small, self-contained topic. Needed later for XOR tricks, bitmask DP and the Trie XOR problem.'),
(14, 14, 'Binary Trees', 'Tree Basics & Traversals, Tree DFS: Paths & Recursion, Tree BFS: Level Order, Tree Construction & Serialization', 'Trees are recursion on a structure. Needs strong recursion (topic 10) and queues (topic 9).'),
(15, 15, 'Binary Search Trees', 'BST Basics, BST Advanced', 'Adds an ordering rule on top of binary trees, so it comes right after them.'),
(16, 16, 'Heap / Priority Queue', 'Top K Elements, Two Heaps, K-way Merge, Heap Design', 'Needs trees (heap is a complete binary tree) and sorting. Unlocks Dijkstra and many greedy problems.'),
(17, 17, 'Greedy', 'Greedy Basics, Greedy with Sorting, Advanced Greedy', 'Easier to recognise once you know sorting, heaps and intervals, and it prepares you for DP (when greedy fails).'),
(18, 18, 'Trie', 'Trie Basics, Trie Applications', 'Specialised tree for strings. Comes after trees and uses the backtracking you already know.'),
(19, 19, 'Graphs (BFS/DFS)', 'Graph Basics, Grid DFS & Flood Fill, Graph BFS & Fewest Steps, Cycle Detection & Bipartite', 'Trees are special graphs. BFS and DFS from earlier now work with cycles and a visited set.'),
(20, 20, 'Topological Sort', 'Kahn''s Algorithm & DFS Topo, Topo Sort + DP', 'Directed-graph ordering. Do it right after BFS/DFS because Kahn''s algorithm is just BFS with in-degrees.'),
(21, 21, 'Union Find', 'DSU Basics, DSU Applications, Minimum Spanning Tree', 'Needs graph basics. A compact structure that replaces DFS for ''are these connected?'' queries.'),
(22, 22, 'Shortest Path', 'Dijkstra, Bellman-Ford, Floyd-Warshall & 0-1 BFS', 'Weighted graphs need a heap (topic 16) and the graph basics (topic 19).'),
(23, 23, 'DP: 1D & Knapsack', 'Fibonacci-Style DP, Unbounded Knapsack (Coins), 0/1 Knapsack & Subset Sum', 'Natural next step after recursion + memoisation. Start with the simplest state (one index).'),
(24, 24, 'DP: Subsequence & States', 'LIS & Subsequence DP, State Machine DP (Stocks)', 'Builds on 1D DP; the state now includes ''what was the last chosen element'' or ''what mode am I in''.'),
(25, 25, 'DP: Grids', 'Grid Path Counting, Grid DP: Squares & Hard Paths', 'First 2D DP. Pure geometry, so it is a gentle way into two-dimensional states.'),
(26, 26, 'DP: Strings', 'Two-String DP, Palindromic & Pattern Matching DP', 'Two-dimensional DP over two strings. The next level once grids feel comfortable.'),
(27, 27, 'DP: Intervals & Bitmask', 'Interval DP, Partition & Mixed DP, Bitmask DP', 'The top of the DP ladder. Needs bit manipulation (13) and all earlier DP types.'),
(28, 28, 'Advanced Topics', 'Segment Tree & Fenwick Tree, String Algorithms (KMP & Hashing)', 'Optional finishing topics. Do these last, after the 29 core patterns are comfortable.');

-- 4. Safely update patterns table to match authentic 29 patterns
SET @col_pc = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'patterns' AND COLUMN_NAME = 'problem_count');
SET @sql3 = IF(@col_pc = 0, 'ALTER TABLE patterns ADD COLUMN problem_count INT NOT NULL DEFAULT 0;', 'SELECT 1;');
PREPARE stmt3 FROM @sql3;
EXECUTE stmt3;
DEALLOCATE PREPARE stmt3;
DELETE FROM patterns;
INSERT INTO patterns (id, topic_id, pattern_name, recognition_clues, core_idea, typical_complexity, problem_count) VALUES
(1, 1, 'Prefix Sum & Difference Array', 'Many range-sum queries, count subarrays with sum k, many range updates', 'pre[i] = sum of first i items; difference array: add at l, subtract at r+1', 'O(n)', 8),
(2, 1, 'Two Pointers', 'Sorted array, pair/triplet with a target, palindrome, in-place removal', 'Move pointers by comparison, or fast pointer reads and slow pointer writes', 'O(n)', 14),
(3, 1, 'Sliding Window', 'Longest/shortest/at-most-k subarray or substring, window of size k', 'Expand right, shrink left while the window is invalid', 'O(n)', 12),
(4, 1, 'Kadane''s Algorithm', 'Maximum sum or product of a contiguous subarray', 'cur = max(x, cur + x); track the best so far', 'O(n)', 6),
(5, 1, 'Merge Intervals', 'Overlapping ranges, scheduling, insert/merge intervals', 'Sort by start (or end), then sweep and merge', 'O(n log n)', 8),
(6, 4, 'Modified Binary Search', 'Sorted or rotated array, first/last occurrence, peak, sorted 2D matrix', 'Halve the search space using lo / hi / mid', 'O(log n)', 13),
(7, 4, 'Binary Search on Answer', '''Minimum possible maximum'', smallest speed/capacity/days', 'Feasibility is monotonic, so binary search the answer range', 'O(n log range)', 4),
(8, 5, 'HashMap / Frequency Counting', 'Duplicates, complement lookup, anagrams, grouping, subarray sum with prefix', 'Trade space for O(1) lookup; pick a good key', 'O(n)', 14),
(9, 6, 'In-place Reversal', 'Reverse a list or part of it, reorder, palindrome list', 'prev, curr, next pointers; use a dummy head', 'O(n), O(1) space', 13),
(10, 7, 'Fast & Slow Pointers', 'Cycle in list/sequence, middle node, duplicate in 1..n', 'Slow moves 1, fast moves 2; they meet if there is a cycle', 'O(n), O(1) space', 3),
(11, 8, 'Monotonic Stack', 'Next greater/smaller element, histogram, stock span', 'Keep the stack ordered; pop when the order breaks', 'O(n)', 7),
(12, 9, 'Monotonic Deque', 'Sliding window maximum/minimum', 'Deque of indices in sorted order', 'O(n)', 2),
(13, 11, 'Divide & Conquer', 'Problem splits into independent halves; count across the split', 'Split, solve each half, combine (merge-sort style)', 'O(n log n)', 6),
(14, 12, 'Backtracking', 'Generate all subsets/permutations/combinations, board constraints', 'Choose, explore, un-choose; prune early', 'exponential', 15),
(15, 13, 'Bit Manipulation', 'Single number, power of two, O(1) extra space, subsets via mask', 'XOR cancels pairs; n & (n-1) clears the lowest set bit', 'O(n) or O(1)', 16),
(16, 14, 'Tree DFS', 'Path sum, depth, diameter, LCA, any answer built from subtrees', 'Recurse on left and right, combine the returned values', 'O(n)', 22),
(17, 14, 'Tree BFS (Level Order)', 'Level by level, right side view, minimum depth, zigzag', 'Queue; process exactly one level per loop', 'O(n)', 8),
(18, 15, 'BST Properties', 'Sorted order, kth smallest, validate, successor, range queries', 'Inorder is sorted; pass (low, high) bounds down', 'O(h)', 13),
(19, 16, 'Top K Elements', 'k largest/smallest/most frequent, k closest, scheduling by priority', 'Min-heap of size k (or max-heap of everything)', 'O(n log k)', 10),
(20, 16, 'Two Heaps', 'Running median, balance two halves of a stream', 'Max-heap for the lower half, min-heap for the upper half', 'O(log n) per insert', 4),
(21, 16, 'K-way Merge', 'Merge k sorted lists, kth smallest across sorted rows', 'Heap holds the current head of each list', 'O(N log k)', 4),
(22, 17, 'Greedy', 'Max/min with a local choice, intervals, scheduling, jump problems', 'Sort, take the locally best option, justify with an exchange argument', 'usually O(n log n)', 14),
(23, 18, 'Trie (Prefix Tree)', 'Prefix search, autocomplete, dictionary words on a grid', 'Tree of characters; each node is a prefix', 'O(L) per word', 9),
(24, 19, 'Graph DFS / BFS (Grid & Components)', 'Islands, connected regions, fewest steps in an unweighted grid', 'DFS/BFS with a visited set; BFS gives shortest unweighted path', 'O(V + E)', 26),
(25, 20, 'Topological Sort', 'Prerequisites, build order, cycle in a directed graph', 'Kahn''s algorithm (in-degree queue) or DFS post-order', 'O(V + E)', 9),
(26, 21, 'Union Find (DSU)', 'Connected components, merging groups, redundant edge, MST', 'find with path compression, union by rank/size', '~O(alpha(n))', 12),
(27, 22, 'Shortest Path (Dijkstra & friends)', 'Weighted graph: minimum cost / time / effort / probability', 'Dijkstra with a min-heap; Bellman-Ford if K stops or negatives', 'O(E log V)', 9),
(28, 23, 'DP: 1D, Knapsack & Subsequence', 'Count ways, min/max with choices, take-or-skip, LIS', 'State = index (+ capacity); build from smaller states', 'O(n) to O(n*W)', 25),
(29, 25, 'DP: Grid, String, Interval & Bitmask', 'Two strings, grid paths, split an interval, subset state', 'dp[i][j] over two dimensions; memoise or tabulate', 'O(n*m)', 35);

-- 5. Update pattern_name for existing questions 1 to 180
UPDATE questions SET pattern_name = 'Foundation' WHERE id = 1;
UPDATE questions SET pattern_name = 'Foundation' WHERE id = 2;
UPDATE questions SET pattern_name = 'Foundation' WHERE id = 3;
UPDATE questions SET pattern_name = 'Foundation' WHERE id = 4;
UPDATE questions SET pattern_name = 'Foundation' WHERE id = 5;
UPDATE questions SET pattern_name = 'Foundation' WHERE id = 6;
UPDATE questions SET pattern_name = 'Foundation' WHERE id = 7;
UPDATE questions SET pattern_name = 'Foundation' WHERE id = 8;
UPDATE questions SET pattern_name = 'Foundation' WHERE id = 9;
UPDATE questions SET pattern_name = 'P2 Two Pointers' WHERE id = 10;
UPDATE questions SET pattern_name = 'P2 Two Pointers' WHERE id = 11;
UPDATE questions SET pattern_name = 'P2 Two Pointers' WHERE id = 12;
UPDATE questions SET pattern_name = 'P2 Two Pointers' WHERE id = 13;
UPDATE questions SET pattern_name = 'P2 Two Pointers' WHERE id = 14;
UPDATE questions SET pattern_name = 'P2 Two Pointers' WHERE id = 15;
UPDATE questions SET pattern_name = 'P2 Two Pointers' WHERE id = 16;
UPDATE questions SET pattern_name = 'P2 Two Pointers' WHERE id = 17;
UPDATE questions SET pattern_name = 'P2 Two Pointers' WHERE id = 18;
UPDATE questions SET pattern_name = 'P2 Two Pointers' WHERE id = 19;
UPDATE questions SET pattern_name = 'P2 Two Pointers' WHERE id = 20;
UPDATE questions SET pattern_name = 'P3 Sliding Window' WHERE id = 21;
UPDATE questions SET pattern_name = 'P3 Sliding Window' WHERE id = 22;
UPDATE questions SET pattern_name = 'P3 Sliding Window' WHERE id = 23;
UPDATE questions SET pattern_name = 'P3 Sliding Window' WHERE id = 24;
UPDATE questions SET pattern_name = 'P3 Sliding Window' WHERE id = 25;
UPDATE questions SET pattern_name = 'P3 Sliding Window' WHERE id = 26;
UPDATE questions SET pattern_name = 'P3 Sliding Window' WHERE id = 27;
UPDATE questions SET pattern_name = 'P3 Sliding Window' WHERE id = 28;
UPDATE questions SET pattern_name = 'P3 Sliding Window' WHERE id = 29;
UPDATE questions SET pattern_name = 'P3 Sliding Window' WHERE id = 30;
UPDATE questions SET pattern_name = 'P3 Sliding Window' WHERE id = 31;
UPDATE questions SET pattern_name = 'P3 Sliding Window' WHERE id = 32;
UPDATE questions SET pattern_name = 'P1 Prefix Sum & Difference Array' WHERE id = 33;
UPDATE questions SET pattern_name = 'P1 Prefix Sum & Difference Array' WHERE id = 34;
UPDATE questions SET pattern_name = 'P1 Prefix Sum & Difference Array' WHERE id = 35;
UPDATE questions SET pattern_name = 'P1 Prefix Sum & Difference Array' WHERE id = 36;
UPDATE questions SET pattern_name = 'P1 Prefix Sum & Difference Array' WHERE id = 37;
UPDATE questions SET pattern_name = 'P1 Prefix Sum & Difference Array' WHERE id = 38;
UPDATE questions SET pattern_name = 'P1 Prefix Sum & Difference Array' WHERE id = 39;
UPDATE questions SET pattern_name = 'P1 Prefix Sum & Difference Array' WHERE id = 40;
UPDATE questions SET pattern_name = 'P4 Kadane''s Algorithm' WHERE id = 41;
UPDATE questions SET pattern_name = 'P4 Kadane''s Algorithm' WHERE id = 42;
UPDATE questions SET pattern_name = 'P4 Kadane''s Algorithm' WHERE id = 43;
UPDATE questions SET pattern_name = 'P4 Kadane''s Algorithm' WHERE id = 44;
UPDATE questions SET pattern_name = 'P4 Kadane''s Algorithm' WHERE id = 45;
UPDATE questions SET pattern_name = 'P4 Kadane''s Algorithm' WHERE id = 46;
UPDATE questions SET pattern_name = 'P5 Merge Intervals' WHERE id = 47;
UPDATE questions SET pattern_name = 'P5 Merge Intervals' WHERE id = 48;
UPDATE questions SET pattern_name = 'P5 Merge Intervals' WHERE id = 49;
UPDATE questions SET pattern_name = 'P5 Merge Intervals' WHERE id = 50;
UPDATE questions SET pattern_name = 'P5 Merge Intervals' WHERE id = 51;
UPDATE questions SET pattern_name = 'P5 Merge Intervals' WHERE id = 52;
UPDATE questions SET pattern_name = 'P5 Merge Intervals' WHERE id = 53;
UPDATE questions SET pattern_name = 'P5 Merge Intervals' WHERE id = 54;
UPDATE questions SET pattern_name = 'Foundation' WHERE id = 55;
UPDATE questions SET pattern_name = 'Foundation' WHERE id = 56;
UPDATE questions SET pattern_name = 'Foundation' WHERE id = 57;
UPDATE questions SET pattern_name = 'Foundation' WHERE id = 58;
UPDATE questions SET pattern_name = 'Foundation' WHERE id = 59;
UPDATE questions SET pattern_name = 'Foundation' WHERE id = 60;
UPDATE questions SET pattern_name = 'Foundation' WHERE id = 61;
UPDATE questions SET pattern_name = 'Foundation' WHERE id = 62;
UPDATE questions SET pattern_name = 'Foundation' WHERE id = 63;
UPDATE questions SET pattern_name = 'Foundation' WHERE id = 64;
UPDATE questions SET pattern_name = 'Foundation' WHERE id = 65;
UPDATE questions SET pattern_name = 'P2 Two Pointers' WHERE id = 66;
UPDATE questions SET pattern_name = 'P2 Two Pointers' WHERE id = 67;
UPDATE questions SET pattern_name = 'P2 Two Pointers' WHERE id = 68;
UPDATE questions SET pattern_name = 'Foundation' WHERE id = 69;
UPDATE questions SET pattern_name = 'Foundation' WHERE id = 70;
UPDATE questions SET pattern_name = 'Foundation' WHERE id = 71;
UPDATE questions SET pattern_name = 'Foundation' WHERE id = 72;
UPDATE questions SET pattern_name = 'Foundation' WHERE id = 73;
UPDATE questions SET pattern_name = 'Foundation' WHERE id = 74;
UPDATE questions SET pattern_name = 'P6 Modified Binary Search' WHERE id = 75;
UPDATE questions SET pattern_name = 'P6 Modified Binary Search' WHERE id = 76;
UPDATE questions SET pattern_name = 'P6 Modified Binary Search' WHERE id = 77;
UPDATE questions SET pattern_name = 'P6 Modified Binary Search' WHERE id = 78;
UPDATE questions SET pattern_name = 'P6 Modified Binary Search' WHERE id = 79;
UPDATE questions SET pattern_name = 'P6 Modified Binary Search' WHERE id = 80;
UPDATE questions SET pattern_name = 'P6 Modified Binary Search' WHERE id = 81;
UPDATE questions SET pattern_name = 'P6 Modified Binary Search' WHERE id = 82;
UPDATE questions SET pattern_name = 'P6 Modified Binary Search' WHERE id = 83;
UPDATE questions SET pattern_name = 'P6 Modified Binary Search' WHERE id = 84;
UPDATE questions SET pattern_name = 'P6 Modified Binary Search' WHERE id = 85;
UPDATE questions SET pattern_name = 'P6 Modified Binary Search' WHERE id = 86;
UPDATE questions SET pattern_name = 'P6 Modified Binary Search' WHERE id = 87;
UPDATE questions SET pattern_name = 'P7 Binary Search on Answer' WHERE id = 88;
UPDATE questions SET pattern_name = 'P7 Binary Search on Answer' WHERE id = 89;
UPDATE questions SET pattern_name = 'P7 Binary Search on Answer' WHERE id = 90;
UPDATE questions SET pattern_name = 'P7 Binary Search on Answer' WHERE id = 91;
UPDATE questions SET pattern_name = 'P8 HashMap / Frequency Counting' WHERE id = 92;
UPDATE questions SET pattern_name = 'P8 HashMap / Frequency Counting' WHERE id = 93;
UPDATE questions SET pattern_name = 'P8 HashMap / Frequency Counting' WHERE id = 94;
UPDATE questions SET pattern_name = 'P8 HashMap / Frequency Counting' WHERE id = 95;
UPDATE questions SET pattern_name = 'P8 HashMap / Frequency Counting' WHERE id = 96;
UPDATE questions SET pattern_name = 'P8 HashMap / Frequency Counting' WHERE id = 97;
UPDATE questions SET pattern_name = 'P8 HashMap / Frequency Counting' WHERE id = 98;
UPDATE questions SET pattern_name = 'P8 HashMap / Frequency Counting' WHERE id = 99;
UPDATE questions SET pattern_name = 'P8 HashMap / Frequency Counting' WHERE id = 100;
UPDATE questions SET pattern_name = 'P8 HashMap / Frequency Counting' WHERE id = 101;
UPDATE questions SET pattern_name = 'P8 HashMap / Frequency Counting' WHERE id = 102;
UPDATE questions SET pattern_name = 'P8 HashMap / Frequency Counting' WHERE id = 103;
UPDATE questions SET pattern_name = 'P8 HashMap / Frequency Counting' WHERE id = 104;
UPDATE questions SET pattern_name = 'P8 HashMap / Frequency Counting' WHERE id = 105;
UPDATE questions SET pattern_name = 'P9 In-place Reversal' WHERE id = 106;
UPDATE questions SET pattern_name = 'P9 In-place Reversal' WHERE id = 107;
UPDATE questions SET pattern_name = 'P9 In-place Reversal' WHERE id = 108;
UPDATE questions SET pattern_name = 'P9 In-place Reversal' WHERE id = 109;
UPDATE questions SET pattern_name = 'P9 In-place Reversal' WHERE id = 110;
UPDATE questions SET pattern_name = 'P9 In-place Reversal' WHERE id = 111;
UPDATE questions SET pattern_name = 'P9 In-place Reversal' WHERE id = 112;
UPDATE questions SET pattern_name = 'P9 In-place Reversal' WHERE id = 113;
UPDATE questions SET pattern_name = 'P9 In-place Reversal' WHERE id = 114;
UPDATE questions SET pattern_name = 'P9 In-place Reversal' WHERE id = 115;
UPDATE questions SET pattern_name = 'P9 In-place Reversal' WHERE id = 116;
UPDATE questions SET pattern_name = 'P9 In-place Reversal' WHERE id = 117;
UPDATE questions SET pattern_name = 'P9 In-place Reversal' WHERE id = 118;
UPDATE questions SET pattern_name = 'P10 Fast & Slow Pointers' WHERE id = 119;
UPDATE questions SET pattern_name = 'P10 Fast & Slow Pointers' WHERE id = 120;
UPDATE questions SET pattern_name = 'P10 Fast & Slow Pointers' WHERE id = 121;
UPDATE questions SET pattern_name = 'Foundation' WHERE id = 122;
UPDATE questions SET pattern_name = 'Foundation' WHERE id = 123;
UPDATE questions SET pattern_name = 'Foundation' WHERE id = 124;
UPDATE questions SET pattern_name = 'Foundation' WHERE id = 125;
UPDATE questions SET pattern_name = 'Foundation' WHERE id = 126;
UPDATE questions SET pattern_name = 'Foundation' WHERE id = 127;
UPDATE questions SET pattern_name = 'Foundation' WHERE id = 128;
UPDATE questions SET pattern_name = 'P11 Monotonic Stack' WHERE id = 129;
UPDATE questions SET pattern_name = 'P11 Monotonic Stack' WHERE id = 130;
UPDATE questions SET pattern_name = 'P11 Monotonic Stack' WHERE id = 131;
UPDATE questions SET pattern_name = 'P11 Monotonic Stack' WHERE id = 132;
UPDATE questions SET pattern_name = 'P11 Monotonic Stack' WHERE id = 133;
UPDATE questions SET pattern_name = 'P11 Monotonic Stack' WHERE id = 134;
UPDATE questions SET pattern_name = 'P11 Monotonic Stack' WHERE id = 135;
UPDATE questions SET pattern_name = 'Foundation' WHERE id = 136;
UPDATE questions SET pattern_name = 'Foundation' WHERE id = 137;
UPDATE questions SET pattern_name = 'Foundation' WHERE id = 138;
UPDATE questions SET pattern_name = 'Foundation' WHERE id = 139;
UPDATE questions SET pattern_name = 'Foundation' WHERE id = 140;
UPDATE questions SET pattern_name = 'Foundation' WHERE id = 141;
UPDATE questions SET pattern_name = 'Foundation' WHERE id = 142;
UPDATE questions SET pattern_name = 'Foundation' WHERE id = 143;
UPDATE questions SET pattern_name = 'Foundation' WHERE id = 144;
UPDATE questions SET pattern_name = 'Foundation' WHERE id = 145;
UPDATE questions SET pattern_name = 'P12 Monotonic Deque' WHERE id = 146;
UPDATE questions SET pattern_name = 'P12 Monotonic Deque' WHERE id = 147;
UPDATE questions SET pattern_name = 'Foundation' WHERE id = 148;
UPDATE questions SET pattern_name = 'Foundation' WHERE id = 149;
UPDATE questions SET pattern_name = 'Foundation' WHERE id = 150;
UPDATE questions SET pattern_name = 'Foundation' WHERE id = 151;
UPDATE questions SET pattern_name = 'Foundation' WHERE id = 152;
UPDATE questions SET pattern_name = 'Foundation' WHERE id = 153;
UPDATE questions SET pattern_name = 'Foundation' WHERE id = 154;
UPDATE questions SET pattern_name = 'Foundation' WHERE id = 155;
UPDATE questions SET pattern_name = 'Foundation' WHERE id = 156;
UPDATE questions SET pattern_name = 'Foundation' WHERE id = 157;
UPDATE questions SET pattern_name = 'Foundation' WHERE id = 158;
UPDATE questions SET pattern_name = 'Foundation' WHERE id = 159;
UPDATE questions SET pattern_name = 'P13 Divide & Conquer' WHERE id = 160;
UPDATE questions SET pattern_name = 'P13 Divide & Conquer' WHERE id = 161;
UPDATE questions SET pattern_name = 'P13 Divide & Conquer' WHERE id = 162;
UPDATE questions SET pattern_name = 'P13 Divide & Conquer' WHERE id = 163;
UPDATE questions SET pattern_name = 'P13 Divide & Conquer' WHERE id = 164;
UPDATE questions SET pattern_name = 'P13 Divide & Conquer' WHERE id = 165;
UPDATE questions SET pattern_name = 'P14 Backtracking' WHERE id = 166;
UPDATE questions SET pattern_name = 'P14 Backtracking' WHERE id = 167;
UPDATE questions SET pattern_name = 'P14 Backtracking' WHERE id = 168;
UPDATE questions SET pattern_name = 'P14 Backtracking' WHERE id = 169;
UPDATE questions SET pattern_name = 'P14 Backtracking' WHERE id = 170;
UPDATE questions SET pattern_name = 'P14 Backtracking' WHERE id = 171;
UPDATE questions SET pattern_name = 'P14 Backtracking' WHERE id = 172;
UPDATE questions SET pattern_name = 'P14 Backtracking' WHERE id = 173;
UPDATE questions SET pattern_name = 'P14 Backtracking' WHERE id = 174;
UPDATE questions SET pattern_name = 'P14 Backtracking' WHERE id = 175;
UPDATE questions SET pattern_name = 'P14 Backtracking' WHERE id = 176;
UPDATE questions SET pattern_name = 'P14 Backtracking' WHERE id = 177;
UPDATE questions SET pattern_name = 'P14 Backtracking' WHERE id = 178;
UPDATE questions SET pattern_name = 'P14 Backtracking' WHERE id = 179;
UPDATE questions SET pattern_name = 'P14 Backtracking' WHERE id = 180;

-- 6. Insert new questions 181 to 403
INSERT IGNORE INTO questions (id, topic_id, section, problem, difficulty, link, key_idea, pattern_name) VALUES
(181, 13, 'Bit Basics', 'Number of 1 Bits', 'Easy', 'https://leetcode.com/problems/number-of-1-bits/', 'n & (n-1) clears the lowest set bit', 'P15 Bit Manipulation'),
(182, 13, 'Bit Basics', 'Power of Four', 'Easy', 'https://leetcode.com/problems/power-of-four/', 'Power of two with the bit at an even position', 'P15 Bit Manipulation'),
(183, 13, 'Bit Basics', 'Counting Bits', 'Easy', 'https://leetcode.com/problems/counting-bits/', 'dp[i] = dp[i >> 1] + (i & 1)', 'P15 Bit Manipulation'),
(184, 13, 'Bit Basics', 'Reverse Bits', 'Easy', 'https://leetcode.com/problems/reverse-bits/', 'Shift result left, push in the lowest bit of n', 'P15 Bit Manipulation'),
(185, 13, 'Bit Basics', 'Hamming Distance', 'Easy', 'https://leetcode.com/problems/hamming-distance/', 'popcount of x XOR y', 'P15 Bit Manipulation'),
(186, 13, 'XOR & Bit Tricks', 'Find the Difference', 'Easy', 'https://leetcode.com/problems/find-the-difference/', 'XOR both strings', 'P15 Bit Manipulation'),
(187, 13, 'XOR & Bit Tricks', 'Single Number II', 'Medium', 'https://leetcode.com/problems/single-number-ii/', 'Count each bit position modulo 3', 'P15 Bit Manipulation'),
(188, 13, 'XOR & Bit Tricks', 'Single Number III', 'Medium', 'https://leetcode.com/problems/single-number-iii/', 'XOR all, then split by one set bit', 'P15 Bit Manipulation'),
(189, 13, 'XOR & Bit Tricks', 'Sum of Two Integers', 'Medium', 'https://leetcode.com/problems/sum-of-two-integers/', 'XOR = sum without carry, (a & b) << 1 = carry', 'P15 Bit Manipulation'),
(190, 13, 'XOR & Bit Tricks', 'Bitwise AND of Numbers Range', 'Medium', 'https://leetcode.com/problems/bitwise-and-of-numbers-range/', 'Common binary prefix of left and right', 'P15 Bit Manipulation'),
(191, 13, 'XOR & Bit Tricks', 'Divide Two Integers', 'Medium', 'https://leetcode.com/problems/divide-two-integers/', 'Subtract the divisor shifted left', 'P15 Bit Manipulation'),
(192, 13, 'XOR & Bit Tricks', 'Gray Code', 'Medium', 'https://leetcode.com/problems/gray-code/', 'i ^ (i >> 1)', 'P15 Bit Manipulation'),
(193, 13, 'Bitmask Problems', 'Total Hamming Distance', 'Medium', 'https://leetcode.com/problems/total-hamming-distance/', 'Per bit: ones * zeros', 'P15 Bit Manipulation'),
(194, 13, 'Bitmask Problems', 'Maximum Product of Word Lengths', 'Medium', 'https://leetcode.com/problems/maximum-product-of-word-lengths/', 'One 26-bit mask per word', 'P15 Bit Manipulation'),
(195, 13, 'Bitmask Problems', 'Minimum Flips to Make a OR b Equal to c', 'Medium', 'https://leetcode.com/problems/minimum-flips-to-make-a-or-b-equal-to-c/', 'Check each bit independently', 'P15 Bit Manipulation'),
(196, 13, 'Bitmask Problems', 'Maximum XOR of Two Numbers in an Array', 'Medium', 'https://leetcode.com/problems/maximum-xor-of-two-numbers-in-an-array/', 'Build the answer bit by bit with a prefix set', 'P15 Bit Manipulation'),
(197, 14, 'Tree Basics & Traversals', 'Maximum Depth of Binary Tree', 'Easy', 'https://leetcode.com/problems/maximum-depth-of-binary-tree/', '1 + max(depth(left), depth(right))', 'P16 Tree DFS'),
(198, 14, 'Tree Basics & Traversals', 'Invert Binary Tree', 'Easy', 'https://leetcode.com/problems/invert-binary-tree/', 'Swap children at every node', 'P16 Tree DFS'),
(199, 14, 'Tree Basics & Traversals', 'Same Tree', 'Easy', 'https://leetcode.com/problems/same-tree/', 'Compare values, then both subtrees', 'P16 Tree DFS'),
(200, 14, 'Tree Basics & Traversals', 'Symmetric Tree', 'Easy', 'https://leetcode.com/problems/symmetric-tree/', 'Mirror compare left.left with right.right', 'P16 Tree DFS'),
(201, 14, 'Tree Basics & Traversals', 'Binary Tree Inorder Traversal', 'Easy', 'https://leetcode.com/problems/binary-tree-inorder-traversal/', 'Left, root, right. Try iterative with a stack', 'P16 Tree DFS'),
(202, 14, 'Tree Basics & Traversals', 'Binary Tree Preorder Traversal', 'Easy', 'https://leetcode.com/problems/binary-tree-preorder-traversal/', 'Root, left, right', 'P16 Tree DFS'),
(203, 14, 'Tree Basics & Traversals', 'Binary Tree Postorder Traversal', 'Easy', 'https://leetcode.com/problems/binary-tree-postorder-traversal/', 'Left, right, root', 'P16 Tree DFS'),
(204, 14, 'Tree Basics & Traversals', 'Path Sum', 'Easy', 'https://leetcode.com/problems/path-sum/', 'Subtract node value going down', 'P16 Tree DFS'),
(205, 14, 'Tree Basics & Traversals', 'Diameter of Binary Tree', 'Easy', 'https://leetcode.com/problems/diameter-of-binary-tree/', 'Best path through node = left height + right height', 'P16 Tree DFS'),
(206, 14, 'Tree Basics & Traversals', 'Balanced Binary Tree', 'Easy', 'https://leetcode.com/problems/balanced-binary-tree/', 'Return height, or -1 if unbalanced', 'P16 Tree DFS'),
(207, 14, 'Tree DFS: Paths & Recursion', 'Subtree of Another Tree', 'Easy', 'https://leetcode.com/problems/subtree-of-another-tree/', 'Same Tree check at every node', 'P16 Tree DFS'),
(208, 14, 'Tree DFS: Paths & Recursion', 'Count Good Nodes in Binary Tree', 'Medium', 'https://leetcode.com/problems/count-good-nodes-in-binary-tree/', 'Pass the max value seen on the path', 'P16 Tree DFS'),
(209, 14, 'Tree DFS: Paths & Recursion', 'Path Sum II', 'Medium', 'https://leetcode.com/problems/path-sum-ii/', 'DFS with a path list, backtrack on return', 'P16 Tree DFS'),
(210, 14, 'Tree DFS: Paths & Recursion', 'Sum Root to Leaf Numbers', 'Medium', 'https://leetcode.com/problems/sum-root-to-leaf-numbers/', 'Carry num * 10 + val downward', 'P16 Tree DFS'),
(211, 14, 'Tree DFS: Paths & Recursion', 'Path Sum III', 'Medium', 'https://leetcode.com/problems/path-sum-iii/', 'Prefix sum + hashmap on a root path', 'P16 Tree DFS'),
(212, 14, 'Tree DFS: Paths & Recursion', 'Lowest Common Ancestor of a Binary Tree', 'Medium', 'https://leetcode.com/problems/lowest-common-ancestor-of-a-binary-tree/', 'If left and right both return non-null, this is LCA', 'P16 Tree DFS'),
(213, 14, 'Tree DFS: Paths & Recursion', 'Flatten Binary Tree to Linked List', 'Medium', 'https://leetcode.com/problems/flatten-binary-tree-to-linked-list/', 'Rewire right pointers in reverse preorder', 'P16 Tree DFS'),
(214, 14, 'Tree DFS: Paths & Recursion', 'Binary Tree Maximum Path Sum', 'Hard', 'https://leetcode.com/problems/binary-tree-maximum-path-sum/', 'Return best single branch, update best bent path', 'P16 Tree DFS'),
(215, 14, 'Tree BFS: Level Order', 'Average of Levels in Binary Tree', 'Easy', 'https://leetcode.com/problems/average-of-levels-in-binary-tree/', 'Sum each level', 'P17 Tree BFS (Level Order)'),
(216, 14, 'Tree BFS: Level Order', 'Minimum Depth of Binary Tree', 'Easy', 'https://leetcode.com/problems/minimum-depth-of-binary-tree/', 'First leaf found by BFS', 'P17 Tree BFS (Level Order)'),
(217, 14, 'Tree BFS: Level Order', 'Binary Tree Level Order Traversal', 'Medium', 'https://leetcode.com/problems/binary-tree-level-order-traversal/', 'Standard level loop', 'P17 Tree BFS (Level Order)'),
(218, 14, 'Tree BFS: Level Order', 'Binary Tree Level Order Traversal II', 'Medium', 'https://leetcode.com/problems/binary-tree-level-order-traversal-ii/', 'Level order, reversed', 'P17 Tree BFS (Level Order)'),
(219, 14, 'Tree BFS: Level Order', 'Binary Tree Right Side View', 'Medium', 'https://leetcode.com/problems/binary-tree-right-side-view/', 'Last node of every level', 'P17 Tree BFS (Level Order)'),
(220, 14, 'Tree BFS: Level Order', 'Binary Tree Zigzag Level Order Traversal', 'Medium', 'https://leetcode.com/problems/binary-tree-zigzag-level-order-traversal/', 'Flip direction every level', 'P17 Tree BFS (Level Order)'),
(221, 14, 'Tree BFS: Level Order', 'Populating Next Right Pointers in Each Node', 'Medium', 'https://leetcode.com/problems/populating-next-right-pointers-in-each-node/', 'Link nodes of the same level', 'P17 Tree BFS (Level Order)'),
(222, 14, 'Tree BFS: Level Order', 'Maximum Width of Binary Tree', 'Medium', 'https://leetcode.com/problems/maximum-width-of-binary-tree/', 'Index nodes like a heap (2i, 2i+1)', 'P17 Tree BFS (Level Order)'),
(223, 14, 'Tree Construction & Serialization', 'Construct Binary Tree from Preorder and Inorder Traversal', 'Medium', 'https://leetcode.com/problems/construct-binary-tree-from-preorder-and-inorder-traversal/', 'Preorder head = root, split inorder', 'P16 Tree DFS'),
(224, 14, 'Tree Construction & Serialization', 'Construct Binary Tree from Inorder and Postorder Traversal', 'Medium', 'https://leetcode.com/problems/construct-binary-tree-from-inorder-and-postorder-traversal/', 'Postorder tail = root, build right first', 'P16 Tree DFS'),
(225, 14, 'Tree Construction & Serialization', 'Maximum Binary Tree', 'Medium', 'https://leetcode.com/problems/maximum-binary-tree/', 'Max is root; or build with a monotonic stack', 'P16 Tree DFS'),
(226, 14, 'Tree Construction & Serialization', 'Serialize and Deserialize Binary Tree', 'Hard', 'https://leetcode.com/problems/serialize-and-deserialize-binary-tree/', 'Preorder with null markers', 'P16 Tree DFS'),
(227, 15, 'BST Basics', 'Search in a Binary Search Tree', 'Easy', 'https://leetcode.com/problems/search-in-a-binary-search-tree/', 'Go left or right by comparison', 'P18 BST Properties'),
(228, 15, 'BST Basics', 'Convert Sorted Array to Binary Search Tree', 'Easy', 'https://leetcode.com/problems/convert-sorted-array-to-binary-search-tree/', 'Middle element becomes the root', 'P18 BST Properties'),
(229, 15, 'BST Basics', 'Minimum Absolute Difference in BST', 'Easy', 'https://leetcode.com/problems/minimum-absolute-difference-in-bst/', 'Inorder neighbours', 'P18 BST Properties'),
(230, 15, 'BST Basics', 'Insert into a Binary Search Tree', 'Medium', 'https://leetcode.com/problems/insert-into-a-binary-search-tree/', 'Walk down and attach at a null', 'P18 BST Properties'),
(231, 15, 'BST Basics', 'Validate Binary Search Tree', 'Medium', 'https://leetcode.com/problems/validate-binary-search-tree/', 'Pass (low, high) bounds', 'P18 BST Properties'),
(232, 15, 'BST Basics', 'Lowest Common Ancestor of a Binary Search Tree', 'Medium', 'https://leetcode.com/problems/lowest-common-ancestor-of-a-binary-search-tree/', 'First node between p and q', 'P18 BST Properties'),
(233, 15, 'BST Basics', 'Delete Node in a BST', 'Medium', 'https://leetcode.com/problems/delete-node-in-a-bst/', '0, 1 or 2 children; use inorder successor', 'P18 BST Properties'),
(234, 15, 'BST Advanced', 'Two Sum IV - Input is a BST', 'Easy', 'https://leetcode.com/problems/two-sum-iv-input-is-a-bst/', 'Inorder list + two pointers, or hash set', 'P18 BST Properties'),
(235, 15, 'BST Advanced', 'Kth Smallest Element in a BST', 'Medium', 'https://leetcode.com/problems/kth-smallest-element-in-a-bst/', 'Inorder, stop at k', 'P18 BST Properties'),
(236, 15, 'BST Advanced', 'Binary Search Tree Iterator', 'Medium', 'https://leetcode.com/problems/binary-search-tree-iterator/', 'Controlled inorder with a stack', 'P18 BST Properties'),
(237, 15, 'BST Advanced', 'Trim a Binary Search Tree', 'Medium', 'https://leetcode.com/problems/trim-a-binary-search-tree/', 'Prune by value range', 'P18 BST Properties'),
(238, 15, 'BST Advanced', 'Balance a Binary Search Tree', 'Medium', 'https://leetcode.com/problems/balance-a-binary-search-tree/', 'Inorder to array, rebuild from middle', 'P18 BST Properties'),
(239, 15, 'BST Advanced', 'Recover Binary Search Tree', 'Medium', 'https://leetcode.com/problems/recover-binary-search-tree/', 'Find the two out-of-order nodes in inorder', 'P18 BST Properties'),
(240, 16, 'Top K Elements', 'Last Stone Weight', 'Easy', 'https://leetcode.com/problems/last-stone-weight/', 'Max-heap simulation', 'P19 Top K Elements'),
(241, 16, 'Top K Elements', 'Kth Largest Element in a Stream', 'Easy', 'https://leetcode.com/problems/kth-largest-element-in-a-stream/', 'Min-heap of size k', 'P19 Top K Elements'),
(242, 16, 'Top K Elements', 'Top K Frequent Elements', 'Medium', 'https://leetcode.com/problems/top-k-frequent-elements/', 'Count, then heap or bucket sort', 'P19 Top K Elements'),
(243, 16, 'Top K Elements', 'Top K Frequent Words', 'Medium', 'https://leetcode.com/problems/top-k-frequent-words/', 'Heap with (freq, word) tie-break', 'P19 Top K Elements'),
(244, 16, 'Top K Elements', 'K Closest Points to Origin', 'Medium', 'https://leetcode.com/problems/k-closest-points-to-origin/', 'Max-heap of size k on distance', 'P19 Top K Elements'),
(245, 16, 'Top K Elements', 'Reorganize String', 'Medium', 'https://leetcode.com/problems/reorganize-string/', 'Always place the most frequent remaining char', 'P19 Top K Elements'),
(246, 16, 'Top K Elements', 'Task Scheduler', 'Medium', 'https://leetcode.com/problems/task-scheduler/', 'Greedy on max frequency, or heap + cooldown queue', 'P19 Top K Elements'),
(247, 16, 'Two Heaps', 'Find Median from Data Stream', 'Hard', 'https://leetcode.com/problems/find-median-from-data-stream/', 'Max-heap low half, min-heap high half', 'P20 Two Heaps'),
(248, 16, 'Two Heaps', 'IPO', 'Hard', 'https://leetcode.com/problems/ipo/', 'Min-heap by capital, max-heap by profit', 'P20 Two Heaps'),
(249, 16, 'Two Heaps', 'Sliding Window Median', 'Hard', 'https://leetcode.com/problems/sliding-window-median/', 'Two heaps with lazy deletion', 'P20 Two Heaps'),
(250, 16, 'Two Heaps', 'Minimum Number of Refueling Stops', 'Hard', 'https://leetcode.com/problems/minimum-number-of-refueling-stops/', 'Max-heap of fuel you drove past', 'P20 Two Heaps'),
(251, 16, 'K-way Merge', 'Kth Smallest Element in a Sorted Matrix', 'Medium', 'https://leetcode.com/problems/kth-smallest-element-in-a-sorted-matrix/', 'Heap of row heads (or binary search)', 'P21 K-way Merge'),
(252, 16, 'K-way Merge', 'Find K Pairs with Smallest Sums', 'Medium', 'https://leetcode.com/problems/find-k-pairs-with-smallest-sums/', 'Heap of (sum, i, j)', 'P21 K-way Merge'),
(253, 16, 'K-way Merge', 'Ugly Number II', 'Medium', 'https://leetcode.com/problems/ugly-number-ii/', 'Three pointers or min-heap', 'P21 K-way Merge'),
(254, 16, 'K-way Merge', 'Smallest Range Covering Elements from K Lists', 'Hard', 'https://leetcode.com/problems/smallest-range-covering-elements-from-k-lists/', 'Heap + track current max', 'P21 K-way Merge'),
(255, 16, 'Heap Design', 'Seat Reservation Manager', 'Medium', 'https://leetcode.com/problems/seat-reservation-manager/', 'Min-heap of free seats', 'P19 Top K Elements'),
(256, 16, 'Heap Design', 'Single-Threaded CPU', 'Medium', 'https://leetcode.com/problems/single-threaded-cpu/', 'Sort by enqueue time + min-heap by duration', 'P19 Top K Elements'),
(257, 16, 'Heap Design', 'Design Twitter', 'Medium', 'https://leetcode.com/problems/design-twitter/', 'Merge the k most recent tweets with a heap', 'P19 Top K Elements'),
(258, 17, 'Greedy Basics', 'Assign Cookies', 'Easy', 'https://leetcode.com/problems/assign-cookies/', 'Sort both, match smallest fit', 'P22 Greedy'),
(259, 17, 'Greedy Basics', 'Lemonade Change', 'Easy', 'https://leetcode.com/problems/lemonade-change/', 'Prefer giving the larger bill as change', 'P22 Greedy'),
(260, 17, 'Greedy Basics', 'Jump Game', 'Medium', 'https://leetcode.com/problems/jump-game/', 'Track farthest reachable index', 'P22 Greedy'),
(261, 17, 'Greedy Basics', 'Jump Game II', 'Medium', 'https://leetcode.com/problems/jump-game-ii/', 'BFS by levels using farthest reach', 'P22 Greedy'),
(262, 17, 'Greedy Basics', 'Gas Station', 'Medium', 'https://leetcode.com/problems/gas-station/', 'Reset start when the running tank goes negative', 'P22 Greedy'),
(263, 17, 'Greedy Basics', 'Hand of Straights', 'Medium', 'https://leetcode.com/problems/hand-of-straights/', 'Always start from the smallest card', 'P22 Greedy'),
(264, 17, 'Greedy Basics', 'Partition Labels', 'Medium', 'https://leetcode.com/problems/partition-labels/', 'Extend the end to last occurrence of every char', 'P22 Greedy'),
(265, 17, 'Greedy with Sorting', 'Maximum Units on a Truck', 'Easy', 'https://leetcode.com/problems/maximum-units-on-a-truck/', 'Sort by units per box', 'P22 Greedy'),
(266, 17, 'Greedy with Sorting', 'Boats to Save People', 'Medium', 'https://leetcode.com/problems/boats-to-save-people/', 'Sort + two pointers', 'P22 Greedy'),
(267, 17, 'Greedy with Sorting', 'Minimum Number of Arrows to Burst Balloons', 'Medium', 'https://leetcode.com/problems/minimum-number-of-arrows-to-burst-balloons/', 'Sort by end, shoot at the end', 'P22 Greedy'),
(268, 17, 'Greedy with Sorting', 'Queue Reconstruction by Height', 'Medium', 'https://leetcode.com/problems/queue-reconstruction-by-height/', 'Sort by height desc, insert by k', 'P22 Greedy'),
(269, 17, 'Greedy with Sorting', 'Candy', 'Hard', 'https://leetcode.com/problems/candy/', 'Two passes: left to right, right to left', 'P22 Greedy'),
(270, 17, 'Advanced Greedy', 'Two City Scheduling', 'Medium', 'https://leetcode.com/problems/two-city-scheduling/', 'Sort by cost difference', 'P22 Greedy'),
(271, 17, 'Advanced Greedy', 'Valid Parenthesis String', 'Medium', 'https://leetcode.com/problems/valid-parenthesis-string/', 'Track min/max open count range', 'P22 Greedy'),
(272, 18, 'Trie Basics', 'Implement Trie (Prefix Tree)', 'Medium', 'https://leetcode.com/problems/implement-trie-prefix-tree/', 'insert / search / startsWith', 'P23 Trie (Prefix Tree)'),
(273, 18, 'Trie Basics', 'Replace Words', 'Medium', 'https://leetcode.com/problems/replace-words/', 'Walk until the first end-of-word', 'P23 Trie (Prefix Tree)'),
(274, 18, 'Trie Basics', 'Map Sum Pairs', 'Medium', 'https://leetcode.com/problems/map-sum-pairs/', 'Store a running sum on every prefix node', 'P23 Trie (Prefix Tree)'),
(275, 18, 'Trie Basics', 'Design Add and Search Words Data Structure', 'Medium', 'https://leetcode.com/problems/design-add-and-search-words-data-structure/', 'DFS through children on ''.''', 'P23 Trie (Prefix Tree)'),
(276, 18, 'Trie Applications', 'Longest Word in Dictionary', 'Medium', 'https://leetcode.com/problems/longest-word-in-dictionary/', 'Only walk nodes that are words', 'P23 Trie (Prefix Tree)'),
(277, 18, 'Trie Applications', 'Search Suggestions System', 'Medium', 'https://leetcode.com/problems/search-suggestions-system/', 'Sorted words + binary search, or trie', 'P23 Trie (Prefix Tree)'),
(278, 18, 'Trie Applications', 'Word Search II', 'Hard', 'https://leetcode.com/problems/word-search-ii/', 'Trie + backtracking on the grid, prune dead branches', 'P23 Trie (Prefix Tree)'),
(279, 18, 'Trie Applications', 'Stream of Characters', 'Hard', 'https://leetcode.com/problems/stream-of-characters/', 'Reverse-word trie, check suffixes', 'P23 Trie (Prefix Tree)'),
(280, 18, 'Trie Applications', 'Palindrome Pairs', 'Hard', 'https://leetcode.com/problems/palindrome-pairs/', 'Trie of reversed words + palindrome check', 'P23 Trie (Prefix Tree)'),
(281, 19, 'Graph Basics', 'Find Center of Star Graph', 'Easy', 'https://leetcode.com/problems/find-center-of-star-graph/', 'Node present in the first two edges', 'P24 Graph DFS / BFS (Grid & Components)'),
(282, 19, 'Graph Basics', 'Find the Town Judge', 'Easy', 'https://leetcode.com/problems/find-the-town-judge/', 'In-degree n-1, out-degree 0', 'P24 Graph DFS / BFS (Grid & Components)'),
(283, 19, 'Graph Basics', 'Find if Path Exists in Graph', 'Easy', 'https://leetcode.com/problems/find-if-path-exists-in-graph/', 'BFS/DFS from source', 'P24 Graph DFS / BFS (Grid & Components)'),
(284, 19, 'Graph Basics', 'All Paths From Source to Target', 'Medium', 'https://leetcode.com/problems/all-paths-from-source-to-target/', 'DFS + backtracking on a DAG', 'P24 Graph DFS / BFS (Grid & Components)'),
(285, 19, 'Graph Basics', 'Clone Graph', 'Medium', 'https://leetcode.com/problems/clone-graph/', 'DFS with old-to-new node map', 'P24 Graph DFS / BFS (Grid & Components)'),
(286, 19, 'Graph Basics', 'Number of Provinces', 'Medium', 'https://leetcode.com/problems/number-of-provinces/', 'Count connected components', 'P24 Graph DFS / BFS (Grid & Components)'),
(287, 19, 'Grid DFS & Flood Fill', 'Flood Fill', 'Easy', 'https://leetcode.com/problems/flood-fill/', 'DFS from the start cell', 'P24 Graph DFS / BFS (Grid & Components)'),
(288, 19, 'Grid DFS & Flood Fill', 'Island Perimeter', 'Easy', 'https://leetcode.com/problems/island-perimeter/', 'Count land-water edges', 'P24 Graph DFS / BFS (Grid & Components)'),
(289, 19, 'Grid DFS & Flood Fill', 'Number of Islands', 'Medium', 'https://leetcode.com/problems/number-of-islands/', 'DFS/BFS from each unvisited land cell', 'P24 Graph DFS / BFS (Grid & Components)'),
(290, 19, 'Grid DFS & Flood Fill', 'Max Area of Island', 'Medium', 'https://leetcode.com/problems/max-area-of-island/', 'Return area from each DFS', 'P24 Graph DFS / BFS (Grid & Components)'),
(291, 19, 'Grid DFS & Flood Fill', 'Number of Closed Islands', 'Medium', 'https://leetcode.com/problems/number-of-closed-islands/', 'Flood the border islands first', 'P24 Graph DFS / BFS (Grid & Components)'),
(292, 19, 'Grid DFS & Flood Fill', 'Number of Enclaves', 'Medium', 'https://leetcode.com/problems/number-of-enclaves/', 'Flood from the border, count what remains', 'P24 Graph DFS / BFS (Grid & Components)'),
(293, 19, 'Grid DFS & Flood Fill', 'Surrounded Regions', 'Medium', 'https://leetcode.com/problems/surrounded-regions/', 'Mark border-connected O, flip the rest', 'P24 Graph DFS / BFS (Grid & Components)'),
(294, 19, 'Grid DFS & Flood Fill', 'Pacific Atlantic Water Flow', 'Medium', 'https://leetcode.com/problems/pacific-atlantic-water-flow/', 'Reverse search from each ocean', 'P24 Graph DFS / BFS (Grid & Components)'),
(295, 19, 'Graph BFS & Fewest Steps', 'Nearest Exit from Entrance in Maze', 'Medium', 'https://leetcode.com/problems/nearest-exit-from-entrance-in-maze/', 'BFS by layers', 'P24 Graph DFS / BFS (Grid & Components)'),
(296, 19, 'Graph BFS & Fewest Steps', 'Rotting Oranges', 'Medium', 'https://leetcode.com/problems/rotting-oranges/', 'Multi-source BFS', 'P24 Graph DFS / BFS (Grid & Components)'),
(297, 19, 'Graph BFS & Fewest Steps', '01 Matrix', 'Medium', 'https://leetcode.com/problems/01-matrix/', 'Multi-source BFS from all zeros', 'P24 Graph DFS / BFS (Grid & Components)'),
(298, 19, 'Graph BFS & Fewest Steps', 'Shortest Path in Binary Matrix', 'Medium', 'https://leetcode.com/problems/shortest-path-in-binary-matrix/', 'BFS with 8 directions', 'P24 Graph DFS / BFS (Grid & Components)'),
(299, 19, 'Graph BFS & Fewest Steps', 'Open the Lock', 'Medium', 'https://leetcode.com/problems/open-the-lock/', 'BFS on lock states', 'P24 Graph DFS / BFS (Grid & Components)'),
(300, 19, 'Graph BFS & Fewest Steps', 'Minimum Genetic Mutation', 'Medium', 'https://leetcode.com/problems/minimum-genetic-mutation/', 'BFS on string states', 'P24 Graph DFS / BFS (Grid & Components)'),
(301, 19, 'Graph BFS & Fewest Steps', 'Snakes and Ladders', 'Medium', 'https://leetcode.com/problems/snakes-and-ladders/', 'BFS on board index', 'P24 Graph DFS / BFS (Grid & Components)'),
(302, 19, 'Graph BFS & Fewest Steps', 'Word Ladder', 'Hard', 'https://leetcode.com/problems/word-ladder/', 'BFS on word transformations', 'P24 Graph DFS / BFS (Grid & Components)'),
(303, 19, 'Cycle Detection & Bipartite', 'Keys and Rooms', 'Medium', 'https://leetcode.com/problems/keys-and-rooms/', 'DFS, count visited', 'P24 Graph DFS / BFS (Grid & Components)'),
(304, 19, 'Cycle Detection & Bipartite', 'Is Graph Bipartite?', 'Medium', 'https://leetcode.com/problems/is-graph-bipartite/', '2-colour with BFS/DFS', 'P24 Graph DFS / BFS (Grid & Components)'),
(305, 19, 'Cycle Detection & Bipartite', 'Possible Bipartition', 'Medium', 'https://leetcode.com/problems/possible-bipartition/', 'Build the dislike graph, 2-colour', 'P24 Graph DFS / BFS (Grid & Components)'),
(306, 19, 'Cycle Detection & Bipartite', 'Find Eventual Safe States', 'Medium', 'https://leetcode.com/problems/find-eventual-safe-states/', 'Reverse graph topo sort or 3-colour DFS', 'P24 Graph DFS / BFS (Grid & Components)'),
(307, 20, 'Kahn''s Algorithm & DFS Topo', 'Course Schedule', 'Medium', 'https://leetcode.com/problems/course-schedule/', 'Kahn''s: can every node be processed?', 'P25 Topological Sort'),
(308, 20, 'Kahn''s Algorithm & DFS Topo', 'Course Schedule II', 'Medium', 'https://leetcode.com/problems/course-schedule-ii/', 'Return the Kahn''s order', 'P25 Topological Sort'),
(309, 20, 'Kahn''s Algorithm & DFS Topo', 'Find All Possible Recipes from Given Supplies', 'Medium', 'https://leetcode.com/problems/find-all-possible-recipes-from-given-supplies/', 'Treat ingredients as in-degree', 'P25 Topological Sort'),
(310, 20, 'Kahn''s Algorithm & DFS Topo', 'Minimum Height Trees', 'Medium', 'https://leetcode.com/problems/minimum-height-trees/', 'Peel leaves layer by layer', 'P25 Topological Sort'),
(311, 20, 'Kahn''s Algorithm & DFS Topo', 'Course Schedule IV', 'Medium', 'https://leetcode.com/problems/course-schedule-iv/', 'Topo order + reachability sets', 'P25 Topological Sort'),
(312, 20, 'Kahn''s Algorithm & DFS Topo', 'All Ancestors of a Node in a Directed Acyclic Graph', 'Medium', 'https://leetcode.com/problems/all-ancestors-of-a-node-in-a-directed-acyclic-graph/', 'Propagate ancestor sets in topo order', 'P25 Topological Sort'),
(313, 20, 'Topo Sort + DP', 'Parallel Courses III', 'Hard', 'https://leetcode.com/problems/parallel-courses-iii/', 'Longest path in a DAG', 'P25 Topological Sort'),
(314, 20, 'Topo Sort + DP', 'Longest Increasing Path in a Matrix', 'Hard', 'https://leetcode.com/problems/longest-increasing-path-in-a-matrix/', 'DFS + memo, or topo by value', 'P25 Topological Sort'),
(315, 20, 'Topo Sort + DP', 'Largest Color Value in a Directed Graph', 'Hard', 'https://leetcode.com/problems/largest-color-value-in-a-directed-graph/', 'Topo order + count per colour', 'P25 Topological Sort'),
(316, 21, 'DSU Basics', 'Number of Operations to Make Network Connected', 'Medium', 'https://leetcode.com/problems/number-of-operations-to-make-network-connected/', 'Components - 1 extra cables needed', 'P26 Union Find (DSU)'),
(317, 21, 'DSU Basics', 'Redundant Connection', 'Medium', 'https://leetcode.com/problems/redundant-connection/', 'Edge whose endpoints already share a root', 'P26 Union Find (DSU)'),
(318, 21, 'DSU Basics', 'Satisfiability of Equality Equations', 'Medium', 'https://leetcode.com/problems/satisfiability-of-equality-equations/', 'Union all ==, then check !=', 'P26 Union Find (DSU)'),
(319, 21, 'DSU Basics', 'Accounts Merge', 'Medium', 'https://leetcode.com/problems/accounts-merge/', 'Union emails per account', 'P26 Union Find (DSU)'),
(320, 21, 'DSU Basics', 'Most Stones Removed with Same Row or Column', 'Medium', 'https://leetcode.com/problems/most-stones-removed-with-same-row-or-column/', 'Union rows with columns', 'P26 Union Find (DSU)'),
(321, 21, 'DSU Applications', 'Smallest String With Swaps', 'Medium', 'https://leetcode.com/problems/smallest-string-with-swaps/', 'Sort characters inside each component', 'P26 Union Find (DSU)'),
(322, 21, 'DSU Applications', 'Evaluate Division', 'Medium', 'https://leetcode.com/problems/evaluate-division/', 'Weighted union find (or graph DFS)', 'P26 Union Find (DSU)'),
(323, 21, 'DSU Applications', 'Regions Cut By Slashes', 'Medium', 'https://leetcode.com/problems/regions-cut-by-slashes/', 'Split each cell into 4 triangles', 'P26 Union Find (DSU)'),
(324, 21, 'DSU Applications', 'Redundant Connection II', 'Hard', 'https://leetcode.com/problems/redundant-connection-ii/', 'Handle two-parent node and cycle cases', 'P26 Union Find (DSU)'),
(325, 21, 'Minimum Spanning Tree', 'Min Cost to Connect All Points', 'Medium', 'https://leetcode.com/problems/min-cost-to-connect-all-points/', 'Kruskal or Prim on complete graph', 'P26 Union Find (DSU)'),
(326, 21, 'Minimum Spanning Tree', 'Find Critical and Pseudo-Critical Edges in Minimum Spanning Tree', 'Hard', 'https://leetcode.com/problems/find-critical-and-pseudo-critical-edges-in-minimum-spanning-tree/', 'Recompute MST with an edge forced or banned', 'P26 Union Find (DSU)'),
(327, 21, 'Minimum Spanning Tree', 'Checking Existence of Edge Length Limited Paths', 'Hard', 'https://leetcode.com/problems/checking-existence-of-edge-length-limited-paths/', 'Offline queries sorted by limit + DSU', 'P26 Union Find (DSU)'),
(328, 22, 'Dijkstra', 'Network Delay Time', 'Medium', 'https://leetcode.com/problems/network-delay-time/', 'Dijkstra, answer = max distance', 'P27 Shortest Path (Dijkstra & friends)'),
(329, 22, 'Dijkstra', 'Path with Maximum Probability', 'Medium', 'https://leetcode.com/problems/path-with-maximum-probability/', 'Dijkstra with a max-heap on probability', 'P27 Shortest Path (Dijkstra & friends)'),
(330, 22, 'Dijkstra', 'Path With Minimum Effort', 'Medium', 'https://leetcode.com/problems/path-with-minimum-effort/', 'Dijkstra where cost = max edge on the path', 'P27 Shortest Path (Dijkstra & friends)'),
(331, 22, 'Dijkstra', 'Number of Ways to Arrive at Destination', 'Medium', 'https://leetcode.com/problems/number-of-ways-to-arrive-at-destination/', 'Dijkstra + count ways on ties', 'P27 Shortest Path (Dijkstra & friends)'),
(332, 22, 'Dijkstra', 'Swim in Rising Water', 'Hard', 'https://leetcode.com/problems/swim-in-rising-water/', 'Dijkstra on max cell value, or binary search + BFS', 'P27 Shortest Path (Dijkstra & friends)'),
(333, 22, 'Bellman-Ford, Floyd-Warshall & 0-1 BFS', 'Cheapest Flights Within K Stops', 'Medium', 'https://leetcode.com/problems/cheapest-flights-within-k-stops/', 'Bellman-Ford with k+1 rounds', 'P27 Shortest Path (Dijkstra & friends)'),
(334, 22, 'Bellman-Ford, Floyd-Warshall & 0-1 BFS', 'Find the City With the Smallest Number of Neighbors at a Threshold Distance', 'Medium', 'https://leetcode.com/problems/find-the-city-with-the-smallest-number-of-neighbors-at-a-threshold-distance/', 'Floyd-Warshall', 'P27 Shortest Path (Dijkstra & friends)'),
(335, 22, 'Bellman-Ford, Floyd-Warshall & 0-1 BFS', 'Minimum Obstacle Removal to Reach Corner', 'Hard', 'https://leetcode.com/problems/minimum-obstacle-removal-to-reach-corner/', '0-1 BFS with a deque', 'P27 Shortest Path (Dijkstra & friends)'),
(336, 22, 'Bellman-Ford, Floyd-Warshall & 0-1 BFS', 'Shortest Path in a Grid with Obstacles Elimination', 'Hard', 'https://leetcode.com/problems/shortest-path-in-a-grid-with-obstacles-elimination/', 'BFS on (cell, removals left)', 'P27 Shortest Path (Dijkstra & friends)'),
(337, 23, 'Fibonacci-Style DP', 'House Robber II', 'Medium', 'https://leetcode.com/problems/house-robber-ii/', 'Run House Robber twice (circle)', 'P28 DP: 1D, Knapsack & Subsequence'),
(338, 23, 'Fibonacci-Style DP', 'Delete and Earn', 'Medium', 'https://leetcode.com/problems/delete-and-earn/', 'Reduces to House Robber on counts', 'P28 DP: 1D, Knapsack & Subsequence'),
(339, 23, 'Unbounded Knapsack (Coins)', 'Coin Change', 'Medium', 'https://leetcode.com/problems/coin-change/', 'Min coins; dp[a] = 1 + dp[a - coin]', 'P28 DP: 1D, Knapsack & Subsequence'),
(340, 23, 'Unbounded Knapsack (Coins)', 'Coin Change II', 'Medium', 'https://leetcode.com/problems/coin-change-ii/', 'Count combinations; coins in the outer loop', 'P28 DP: 1D, Knapsack & Subsequence'),
(341, 23, 'Unbounded Knapsack (Coins)', 'Combination Sum IV', 'Medium', 'https://leetcode.com/problems/combination-sum-iv/', 'Count permutations; amount in the outer loop', 'P28 DP: 1D, Knapsack & Subsequence'),
(342, 23, 'Unbounded Knapsack (Coins)', 'Perfect Squares', 'Medium', 'https://leetcode.com/problems/perfect-squares/', 'Coin change with squares', 'P28 DP: 1D, Knapsack & Subsequence'),
(343, 23, 'Unbounded Knapsack (Coins)', 'Integer Break', 'Medium', 'https://leetcode.com/problems/integer-break/', 'Best split into parts', 'P28 DP: 1D, Knapsack & Subsequence'),
(344, 23, 'Unbounded Knapsack (Coins)', 'Minimum Cost For Tickets', 'Medium', 'https://leetcode.com/problems/minimum-cost-for-tickets/', 'dp over days', 'P28 DP: 1D, Knapsack & Subsequence'),
(345, 23, 'Unbounded Knapsack (Coins)', 'Word Break', 'Medium', 'https://leetcode.com/problems/word-break/', 'dp[i] = any dp[j] with word s[j:i]', 'P28 DP: 1D, Knapsack & Subsequence'),
(346, 23, '0/1 Knapsack & Subset Sum', 'Partition Equal Subset Sum', 'Medium', 'https://leetcode.com/problems/partition-equal-subset-sum/', 'Subset sum to total/2', 'P28 DP: 1D, Knapsack & Subsequence'),
(347, 23, '0/1 Knapsack & Subset Sum', 'Last Stone Weight II', 'Medium', 'https://leetcode.com/problems/last-stone-weight-ii/', 'Minimise the difference of two subsets', 'P28 DP: 1D, Knapsack & Subsequence'),
(348, 23, '0/1 Knapsack & Subset Sum', 'Target Sum', 'Medium', 'https://leetcode.com/problems/target-sum/', 'Count subsets with a given sum', 'P28 DP: 1D, Knapsack & Subsequence'),
(349, 23, '0/1 Knapsack & Subset Sum', 'Ones and Zeroes', 'Medium', 'https://leetcode.com/problems/ones-and-zeroes/', '2D knapsack: zeros and ones budget', 'P28 DP: 1D, Knapsack & Subsequence'),
(350, 23, '0/1 Knapsack & Subset Sum', 'Number of Dice Rolls With Target Sum', 'Medium', 'https://leetcode.com/problems/number-of-dice-rolls-with-target-sum/', 'dp[dice][sum]', 'P28 DP: 1D, Knapsack & Subsequence'),
(351, 24, 'LIS & Subsequence DP', 'Longest Continuous Increasing Subsequence', 'Easy', 'https://leetcode.com/problems/longest-continuous-increasing-subsequence/', 'Reset the counter when the order breaks', 'P28 DP: 1D, Knapsack & Subsequence'),
(352, 24, 'LIS & Subsequence DP', 'Longest Increasing Subsequence', 'Medium', 'https://leetcode.com/problems/longest-increasing-subsequence/', 'dp O(n^2) or patience sorting O(n log n)', 'P28 DP: 1D, Knapsack & Subsequence'),
(353, 24, 'LIS & Subsequence DP', 'Number of Longest Increasing Subsequence', 'Medium', 'https://leetcode.com/problems/number-of-longest-increasing-subsequence/', 'Track length and count', 'P28 DP: 1D, Knapsack & Subsequence'),
(354, 24, 'LIS & Subsequence DP', 'Maximum Length of Pair Chain', 'Medium', 'https://leetcode.com/problems/maximum-length-of-pair-chain/', 'Sort by end, greedy or LIS', 'P28 DP: 1D, Knapsack & Subsequence'),
(355, 24, 'LIS & Subsequence DP', 'Largest Divisible Subset', 'Medium', 'https://leetcode.com/problems/largest-divisible-subset/', 'Sort, LIS with divisibility', 'P28 DP: 1D, Knapsack & Subsequence'),
(356, 24, 'LIS & Subsequence DP', 'Longest String Chain', 'Medium', 'https://leetcode.com/problems/longest-string-chain/', 'Sort by length, dp over predecessors', 'P28 DP: 1D, Knapsack & Subsequence'),
(357, 24, 'LIS & Subsequence DP', 'Russian Doll Envelopes', 'Hard', 'https://leetcode.com/problems/russian-doll-envelopes/', 'Sort width asc, height desc, then LIS', 'P28 DP: 1D, Knapsack & Subsequence'),
(358, 24, 'State Machine DP (Stocks)', 'Best Time to Buy and Sell Stock with Cooldown', 'Medium', 'https://leetcode.com/problems/best-time-to-buy-and-sell-stock-with-cooldown/', 'States: hold, sold, rest', 'P28 DP: 1D, Knapsack & Subsequence'),
(359, 24, 'State Machine DP (Stocks)', 'Best Time to Buy and Sell Stock with Transaction Fee', 'Medium', 'https://leetcode.com/problems/best-time-to-buy-and-sell-stock-with-transaction-fee/', 'Hold / free with fee on sell', 'P28 DP: 1D, Knapsack & Subsequence'),
(360, 24, 'State Machine DP (Stocks)', 'Best Time to Buy and Sell Stock III', 'Hard', 'https://leetcode.com/problems/best-time-to-buy-and-sell-stock-iii/', 'At most 2 transactions, 4 states', 'P28 DP: 1D, Knapsack & Subsequence'),
(361, 24, 'State Machine DP (Stocks)', 'Best Time to Buy and Sell Stock IV', 'Hard', 'https://leetcode.com/problems/best-time-to-buy-and-sell-stock-iv/', 'dp[k][state]', 'P28 DP: 1D, Knapsack & Subsequence'),
(362, 25, 'Grid Path Counting', 'Unique Paths', 'Medium', 'https://leetcode.com/problems/unique-paths/', 'dp[i][j] = up + left', 'P29 DP: Grid, String, Interval & Bitmask'),
(363, 25, 'Grid Path Counting', 'Unique Paths II', 'Medium', 'https://leetcode.com/problems/unique-paths-ii/', 'Obstacle cells contribute 0', 'P29 DP: Grid, String, Interval & Bitmask'),
(364, 25, 'Grid Path Counting', 'Minimum Path Sum', 'Medium', 'https://leetcode.com/problems/minimum-path-sum/', 'min(up, left) + cost', 'P29 DP: Grid, String, Interval & Bitmask'),
(365, 25, 'Grid Path Counting', 'Triangle', 'Medium', 'https://leetcode.com/problems/triangle/', 'Bottom-up from the last row', 'P29 DP: Grid, String, Interval & Bitmask'),
(366, 25, 'Grid Path Counting', 'Minimum Falling Path Sum', 'Medium', 'https://leetcode.com/problems/minimum-falling-path-sum/', 'min of 3 cells above', 'P29 DP: Grid, String, Interval & Bitmask'),
(367, 25, 'Grid DP: Squares & Hard Paths', 'Maximal Square', 'Medium', 'https://leetcode.com/problems/maximal-square/', 'min(up, left, diag) + 1', 'P29 DP: Grid, String, Interval & Bitmask'),
(368, 25, 'Grid DP: Squares & Hard Paths', 'Count Square Submatrices with All Ones', 'Medium', 'https://leetcode.com/problems/count-square-submatrices-with-all-ones/', 'Same recurrence, sum all cells', 'P29 DP: Grid, String, Interval & Bitmask'),
(369, 25, 'Grid DP: Squares & Hard Paths', 'Dungeon Game', 'Hard', 'https://leetcode.com/problems/dungeon-game/', 'Fill backwards from the princess', 'P29 DP: Grid, String, Interval & Bitmask'),
(370, 25, 'Grid DP: Squares & Hard Paths', 'Cherry Pickup', 'Hard', 'https://leetcode.com/problems/cherry-pickup/', 'Two walkers moving together', 'P29 DP: Grid, String, Interval & Bitmask'),
(371, 26, 'Two-String DP', 'Is Subsequence', 'Easy', 'https://leetcode.com/problems/is-subsequence/', 'Two pointers (or dp)', 'P29 DP: Grid, String, Interval & Bitmask'),
(372, 26, 'Two-String DP', 'Longest Common Subsequence', 'Medium', 'https://leetcode.com/problems/longest-common-subsequence/', 'Match: 1 + diagonal. Else max(up, left)', 'P29 DP: Grid, String, Interval & Bitmask'),
(373, 26, 'Two-String DP', 'Uncrossed Lines', 'Medium', 'https://leetcode.com/problems/uncrossed-lines/', 'LCS in disguise', 'P29 DP: Grid, String, Interval & Bitmask'),
(374, 26, 'Two-String DP', 'Delete Operation for Two Strings', 'Medium', 'https://leetcode.com/problems/delete-operation-for-two-strings/', 'len(a) + len(b) - 2 * LCS', 'P29 DP: Grid, String, Interval & Bitmask'),
(375, 26, 'Two-String DP', 'Edit Distance', 'Medium', 'https://leetcode.com/problems/edit-distance/', 'min(insert, delete, replace) + 1', 'P29 DP: Grid, String, Interval & Bitmask'),
(376, 26, 'Two-String DP', 'Minimum ASCII Delete Sum for Two Strings', 'Medium', 'https://leetcode.com/problems/minimum-ascii-delete-sum-for-two-strings/', 'LCS with ASCII weights', 'P29 DP: Grid, String, Interval & Bitmask'),
(377, 26, 'Two-String DP', 'Distinct Subsequences', 'Hard', 'https://leetcode.com/problems/distinct-subsequences/', 'Count ways: skip or use a matching char', 'P29 DP: Grid, String, Interval & Bitmask'),
(378, 26, 'Two-String DP', 'Interleaving String', 'Medium', 'https://leetcode.com/problems/interleaving-string/', 'dp[i][j] = used i of s1 and j of s2', 'P29 DP: Grid, String, Interval & Bitmask'),
(379, 26, 'Palindromic & Pattern Matching DP', 'Longest Palindromic Subsequence', 'Medium', 'https://leetcode.com/problems/longest-palindromic-subsequence/', 'LCS of s and reverse(s)', 'P29 DP: Grid, String, Interval & Bitmask'),
(380, 26, 'Palindromic & Pattern Matching DP', 'Minimum Insertion Steps to Make a String Palindrome', 'Hard', 'https://leetcode.com/problems/minimum-insertion-steps-to-make-a-string-palindrome/', 'n - LPS', 'P29 DP: Grid, String, Interval & Bitmask'),
(381, 26, 'Palindromic & Pattern Matching DP', 'Palindrome Partitioning II', 'Hard', 'https://leetcode.com/problems/palindrome-partitioning-ii/', 'Precompute palindromes, then 1D dp', 'P29 DP: Grid, String, Interval & Bitmask'),
(382, 26, 'Palindromic & Pattern Matching DP', 'Wildcard Matching', 'Hard', 'https://leetcode.com/problems/wildcard-matching/', '''*'' = skip or consume', 'P29 DP: Grid, String, Interval & Bitmask'),
(383, 26, 'Palindromic & Pattern Matching DP', 'Regular Expression Matching', 'Hard', 'https://leetcode.com/problems/regular-expression-matching/', '''x*'' = zero or more of x', 'P29 DP: Grid, String, Interval & Bitmask'),
(384, 26, 'Palindromic & Pattern Matching DP', 'Shortest Common Supersequence', 'Hard', 'https://leetcode.com/problems/shortest-common-supersequence/', 'Build it from the LCS table', 'P29 DP: Grid, String, Interval & Bitmask'),
(385, 27, 'Interval DP', 'Unique Binary Search Trees', 'Medium', 'https://leetcode.com/problems/unique-binary-search-trees/', 'Catalan numbers: sum of left * right', 'P29 DP: Grid, String, Interval & Bitmask'),
(386, 27, 'Interval DP', 'Predict the Winner', 'Medium', 'https://leetcode.com/problems/predict-the-winner/', 'dp[l][r] = best score difference', 'P29 DP: Grid, String, Interval & Bitmask'),
(387, 27, 'Interval DP', 'Guess Number Higher or Lower II', 'Medium', 'https://leetcode.com/problems/guess-number-higher-or-lower-ii/', 'Minimax over a split point', 'P29 DP: Grid, String, Interval & Bitmask'),
(388, 27, 'Interval DP', 'Minimum Cost to Cut a Stick', 'Hard', 'https://leetcode.com/problems/minimum-cost-to-cut-a-stick/', 'Matrix-chain style dp', 'P29 DP: Grid, String, Interval & Bitmask'),
(389, 27, 'Interval DP', 'Burst Balloons', 'Hard', 'https://leetcode.com/problems/burst-balloons/', 'Think of the LAST balloon to burst', 'P29 DP: Grid, String, Interval & Bitmask'),
(390, 27, 'Partition & Mixed DP', 'Partition Array for Maximum Sum', 'Medium', 'https://leetcode.com/problems/partition-array-for-maximum-sum/', 'dp[i] = best over last k elements', 'P29 DP: Grid, String, Interval & Bitmask'),
(391, 27, 'Partition & Mixed DP', 'Out of Boundary Paths', 'Medium', 'https://leetcode.com/problems/out-of-boundary-paths/', 'dp[moves][r][c]', 'P29 DP: Grid, String, Interval & Bitmask'),
(392, 27, 'Partition & Mixed DP', 'Longest Valid Parentheses', 'Hard', 'https://leetcode.com/problems/longest-valid-parentheses/', 'dp or stack of indices', 'P29 DP: Grid, String, Interval & Bitmask'),
(393, 27, 'Partition & Mixed DP', 'Maximum Profit in Job Scheduling', 'Hard', 'https://leetcode.com/problems/maximum-profit-in-job-scheduling/', 'Sort by end + binary search + dp', 'P29 DP: Grid, String, Interval & Bitmask'),
(394, 27, 'Bitmask DP', 'Fair Distribution of Cookies', 'Medium', 'https://leetcode.com/problems/fair-distribution-of-cookies/', 'Backtracking or mask dp', 'P29 DP: Grid, String, Interval & Bitmask'),
(395, 27, 'Bitmask DP', 'Shortest Path Visiting All Nodes', 'Hard', 'https://leetcode.com/problems/shortest-path-visiting-all-nodes/', 'BFS on (node, visited mask)', 'P29 DP: Grid, String, Interval & Bitmask'),
(396, 27, 'Bitmask DP', 'Smallest Sufficient Team', 'Hard', 'https://leetcode.com/problems/smallest-sufficient-team/', 'dp over skill mask', 'P29 DP: Grid, String, Interval & Bitmask'),
(397, 28, 'Segment Tree & Fenwick Tree', 'Range Sum Query - Mutable', 'Medium', 'https://leetcode.com/problems/range-sum-query-mutable/', 'Fenwick tree or segment tree', 'Bonus'),
(398, 28, 'Segment Tree & Fenwick Tree', 'My Calendar I', 'Medium', 'https://leetcode.com/problems/my-calendar-i/', 'Sorted intervals, or segment tree', 'Bonus'),
(399, 28, 'Segment Tree & Fenwick Tree', 'Count of Range Sum', 'Hard', 'https://leetcode.com/problems/count-of-range-sum/', 'Prefix sums + merge sort or Fenwick', 'Bonus'),
(400, 28, 'String Algorithms (KMP & Hashing)', 'Repeated Substring Pattern', 'Easy', 'https://leetcode.com/problems/repeated-substring-pattern/', 'Prefix function, or (s+s)[1:-1] contains s', 'Bonus'),
(401, 28, 'String Algorithms (KMP & Hashing)', 'Longest Happy Prefix', 'Hard', 'https://leetcode.com/problems/longest-happy-prefix/', 'KMP prefix function', 'Bonus'),
(402, 28, 'String Algorithms (KMP & Hashing)', 'Shortest Palindrome', 'Hard', 'https://leetcode.com/problems/shortest-palindrome/', 'KMP on s + ''#'' + reverse(s)', 'Bonus'),
(403, 28, 'String Algorithms (KMP & Hashing)', 'Longest Duplicate Substring', 'Hard', 'https://leetcode.com/problems/longest-duplicate-substring/', 'Binary search + rolling hash', 'Bonus');

-- 7. Hybrid Personalized Roadmap Tables
CREATE TABLE IF NOT EXISTS roadmaps (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    name VARCHAR(150) NOT NULL,
    duration_days INT NOT NULL,
    start_date DATE NOT NULL,
    target_end_date DATE NOT NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE',
    timezone VARCHAR(50) NOT NULL DEFAULT 'UTC',
    question_count_at_creation INT NOT NULL,
    schedule_version INT NOT NULL DEFAULT 1,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_roadmaps_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_roadmaps_user_status (user_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS roadmap_days (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    roadmap_id BIGINT NOT NULL,
    day_number INT NOT NULL,
    scheduled_date DATE NOT NULL,
    planned_question_count INT NOT NULL DEFAULT 0,
    status VARCHAR(50) NOT NULL DEFAULT 'upcoming',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_roadmap_days_roadmap FOREIGN KEY (roadmap_id) REFERENCES roadmaps(id) ON DELETE CASCADE,
    UNIQUE KEY uk_roadmap_day (roadmap_id, day_number),
    INDEX idx_roadmap_days_sched (roadmap_id, scheduled_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS roadmap_tasks (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    roadmap_id BIGINT NOT NULL,
    roadmap_day_id BIGINT NULL,
    question_id INT NOT NULL,
    assignment_status VARCHAR(50) NOT NULL DEFAULT 'PENDING',
    assigned_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    completed_at TIMESTAMP NULL,
    display_order INT NOT NULL DEFAULT 0,
    CONSTRAINT fk_roadmap_tasks_roadmap FOREIGN KEY (roadmap_id) REFERENCES roadmaps(id) ON DELETE CASCADE,
    CONSTRAINT fk_roadmap_tasks_day FOREIGN KEY (roadmap_day_id) REFERENCES roadmap_days(id) ON DELETE SET NULL,
    CONSTRAINT fk_roadmap_tasks_question FOREIGN KEY (question_id) REFERENCES questions(id),
    UNIQUE KEY uk_roadmap_question (roadmap_id, question_id),
    INDEX idx_roadmap_tasks_day (roadmap_day_id),
    INDEX idx_roadmap_tasks_status (roadmap_id, assignment_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS roadmap_revisions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    roadmap_id BIGINT NOT NULL,
    previous_schedule_version INT NOT NULL,
    new_schedule_version INT NOT NULL,
    reason VARCHAR(255) NOT NULL,
    old_target_end_date DATE NOT NULL,
    new_target_end_date DATE NOT NULL,
    old_daily_workload INT NULL,
    new_daily_workload INT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_roadmap_revisions_roadmap FOREIGN KEY (roadmap_id) REFERENCES roadmaps(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

package com.dapcode.backend_core.service.submission;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.when;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import com.dapcode.backend_core.dto.submission.SubmissionResponse;
import com.dapcode.backend_core.dto.submission.SubmitCodeRequest;
import com.dapcode.backend_core.entity.Problem;
import com.dapcode.backend_core.entity.Submission;
import com.dapcode.backend_core.entity.Users;
import com.dapcode.backend_core.judge0.Judge0Client;
import com.dapcode.backend_core.judge0.Judge0Response;
import com.dapcode.backend_core.judge0.Judge0SubmissionRequest;
import com.dapcode.backend_core.repository.ProblemRepository;
import com.dapcode.backend_core.repository.SubmissionRepository;
import com.dapcode.backend_core.repository.UserRepository;

@SpringBootTest
class SubmissionConcurrencyIntegrationTest {

    @Autowired
    private SubmissionService submissionService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ProblemRepository problemRepository;

    @Autowired
    private SubmissionRepository submissionRepository;

    @MockitoBean
    private Judge0Client judge0Client;

    @Test
    @DisplayName("Nộp 6 bài song song (4 bài khác nhau + 2 bài trùng lặp) -> XP chính xác tuyệt đối, Streak = 1")
    void shouldPreserveExactXpAndStreakUnderConcurrentSubmissions() throws Exception {
        when(judge0Client.executeBatch(anyList())).thenAnswer(invocation -> {
            List<Judge0SubmissionRequest> reqs = invocation.getArgument(0);
            Thread.sleep(150);
            return reqs.stream().map(req -> {
                Judge0Response res = new Judge0Response();
                Judge0Response.Status st = new Judge0Response.Status();
                st.setId(3);
                st.setDescription("Accepted");
                res.setStatus(st);
                String expected = req.getExpected_output() != null ? req.getExpected_output() : "";
                res.setStdout(Base64.getEncoder().encodeToString(expected.getBytes(StandardCharsets.UTF_8)));
                res.setTime(0.01);
                res.setMemory(1024);
                return res;
            }).toList();
        });

        List<String> uniqueSlugs = List.of("two-sum", "contains-duplicate", "valid-anagram", "group-anagrams");
        int expectedTotalXp = 0;
        for (String slug : uniqueSlugs) {
            Problem p = problemRepository.findBySlug(slug).orElseThrow();
            expectedTotalXp += switch (p.getDifficulty().toLowerCase()) {
                case "easy" -> 20;
                case "medium" -> 50;
                case "hard" -> 100;
                default -> 20;
            };
        }

        List<String> submissionSlugs = List.of(
                "two-sum", "contains-duplicate", "valid-anagram", "group-anagrams", "two-sum", "two-sum");

        String uniqueSuffix = UUID.randomUUID().toString().substring(0, 8);
        Users tempUser = userRepository.save(Users.builder()
                .username("qa_race_" + uniqueSuffix)
                .email("qa_race_" + uniqueSuffix + "@dapcode.io")
                .passwordHash("dummy_hash")
                .role("ROLE_USER")
                .xp(0)
                .streakCount(0)
                .isActive(true)
                .build());

        ExecutorService pool = Executors.newFixedThreadPool(submissionSlugs.size());
        try {
            CountDownLatch ready = new CountDownLatch(submissionSlugs.size());
            CountDownLatch start = new CountDownLatch(1);
            List<Future<SubmissionResponse>> futures = new ArrayList<>();

            for (String slug : submissionSlugs) {
                futures.add(pool.submit(() -> {
                    ready.countDown();
                    start.await(5, TimeUnit.SECONDS);
                    SubmitCodeRequest req = SubmitCodeRequest.builder()
                            .problemSlug(slug)
                            .userId(tempUser.getId())
                            .languageId(71)
                            .sourceCode("class Solution:\n    def solve(self): return None")
                            .build();
                    return submissionService.submitAndEvaluate(req);
                }));
            }

            ready.await(5, TimeUnit.SECONDS);
            start.countDown();

            int sumReturnedXp = 0;
            for (Future<SubmissionResponse> f : futures) {
                SubmissionResponse res = f.get(30, TimeUnit.SECONDS);
                assertEquals("ACCEPTED", res.getStatus());
                sumReturnedXp += res.getXpEarned();
            }

            Users reloaded = userRepository.findById(tempUser.getId()).orElseThrow();
            assertEquals(expectedTotalXp, reloaded.getXp(),
                    "DB XP phải khớp chính xác tổng XP 4 bài duy nhất, không thất thoát và không cộng đúp");
            assertEquals(expectedTotalXp, sumReturnedXp,
                    "Tổng xpEarned trả về qua API phải khớp chính xác DB XP");
            assertEquals(1, reloaded.getStreakCount(),
                    "Daily streak trong cùng 1 ngày phải bằng đúng 1");
        } finally {
            pool.shutdownNow();
            List<Submission> createdSubs = submissionRepository.findByUserIdOrderByCreatedAtDesc(tempUser.getId());
            submissionRepository.deleteAll(createdSubs);
            userRepository.deleteById(tempUser.getId());
        }
    }
}

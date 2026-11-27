package com.dapcode.backend_core.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.dapcode.backend_core.ai.AiHintRequest;
import com.dapcode.backend_core.ai.AiHintResponse;
import com.dapcode.backend_core.ai.AiServiceClient;
import com.dapcode.backend_core.common.ApiResponse;
import com.dapcode.backend_core.entity.Users;
import com.dapcode.backend_core.repository.ProblemRepository;

import org.springframework.web.bind.annotation.RequestBody;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@RestController
@RequestMapping("/api/v1/ai")
@Slf4j
@RequiredArgsConstructor
public class AiController {
    private final AiServiceClient aiServiceClient;
    private final ProblemRepository problemRepository;

    @PostMapping("/hint")
    public ApiResponse<AiHintResponse> getHint(@AuthenticationPrincipal Users currUser,
            @Valid @RequestBody AiHintRequest req) {
        log.info("User id={} xin gợi ý bài toán: problemSlug={}, hintLevel={}",
                currUser != null ? currUser.getId() : "anonymous",
                req.getProblemSlug(),
                req.getHintLevel());

        if (req.getProblemSlug() != null && !req.getProblemSlug().isBlank()) {
            problemRepository.findBySlug(req.getProblemSlug()).ifPresent(problem -> {
                req.setProblemTitle(problem.getTitle());
                req.setProblemDifficulty(problem.getDifficulty());
                req.setProblemCategory(problem.getCategory());
                req.setProblemDescription(problem.getDescriptionMarkdown());
            });
        }

        AiHintResponse res = aiServiceClient.getHint(req);
        return ApiResponse.success(res);
    }
}

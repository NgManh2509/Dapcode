package com.dapcode.backend_core.repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.EntityGraph;

import com.dapcode.backend_core.entity.Submission;

public interface SubmissionRepository extends JpaRepository<Submission, UUID> {
    List<Submission> findByUserIdOrderByCreatedAtDesc(UUID userId);

    @EntityGraph(attributePaths = { "user", "problem" })
    List<Submission> findByUserIdAndProblemIdOrderByCreatedAtDesc(UUID userId, UUID problemId);

    @EntityGraph(attributePaths = { "problem" })
    List<Submission> findTop50ByUserIdOrderByCreatedAtDesc(UUID userId);

    @EntityGraph(attributePaths = { "problem" })
    List<Submission> findTop50ByUserIdAndProblemIdOrderByCreatedAtDesc(UUID userId, UUID problemId);

    long countByStatus(String status);

    @EntityGraph(attributePaths = { "user", "problem" })
    List<Submission> findTop5ByOrderByCreatedAtDesc();

    List<Submission> findByCreatedAtAfterOrderByCreatedAtAsc(Instant after);

    @Query("SELECT DISTINCT s.problem.slug FROM Submission s WHERE s.user.id = :userId AND s.status = 'ACCEPTED'")
    List<String> findSolvedProblemSlugsByUserId(@Param("userId") UUID userId);

    boolean existsByUserIdAndProblemIdAndStatus(UUID userId, UUID problemId, String status);

    Optional<Submission> findFirstByUserIdAndStatusOrderByCreatedAtDesc(UUID userId, String status);

}

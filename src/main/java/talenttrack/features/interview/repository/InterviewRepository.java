package talenttrack.features.interview.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import talenttrack.features.interview.model.Interview;
import talenttrack.shared.model.enums.InterviewStatus;

@Repository
public interface InterviewRepository extends JpaRepository<Interview, Long> {

    List<Interview> findByApplicationId(Long applicationId);

    List<Interview> findByInterviewerId(Long interviewerId);

    List<Interview> findByStatus(InterviewStatus status);

    Page<Interview> findByStatus(InterviewStatus status, Pageable pageable);

    List<Interview> findByScheduledAtBetween(LocalDateTime start, LocalDateTime end);

    /**
         * Find all interviews for a candidate.
         * Used to enforce duplicate scheduling rules across jobs and roles.
     */
    @Query("SELECT i FROM Interview i WHERE i.application.candidate.id = :candidateId " +
            "ORDER BY i.scheduledAt DESC")
        List<Interview> findByCandidateId(@Param("candidateId") Long candidateId);
}

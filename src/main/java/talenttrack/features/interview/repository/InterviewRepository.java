package talenttrack.features.interview.repository;

import talenttrack.features.interview.model.Interview;
import talenttrack.shared.model.enums.InterviewStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface InterviewRepository extends JpaRepository<Interview, Long> {

    List<Interview> findByApplicationId(Long applicationId);

    List<Interview> findByInterviewerId(Long interviewerId);

    List<Interview> findByStatus(InterviewStatus status);

    Page<Interview> findByStatus(InterviewStatus status, Pageable pageable);

    List<Interview> findByScheduledAtBetween(LocalDateTime start, LocalDateTime end);
}

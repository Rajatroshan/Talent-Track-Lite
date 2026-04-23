package talenttrack.features.application.repository;

import talenttrack.features.application.model.Application;
import talenttrack.shared.model.enums.ApplicationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ApplicationRepository extends JpaRepository<Application, Long> {

    List<Application> findByCandidateId(Long candidateId);

    List<Application> findByJobId(Long jobId);

    List<Application> findByStatus(ApplicationStatus status);

    Page<Application> findByStatus(ApplicationStatus status, Pageable pageable);

    boolean existsByJobIdAndCandidateId(Long jobId, Long candidateId);

    long countByStatus(ApplicationStatus status);

    List<Application> findTop5ByOrderByAppliedAtDesc();
}

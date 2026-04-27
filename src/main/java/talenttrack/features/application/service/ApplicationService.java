package talenttrack.features.application.service;

import java.time.LocalDateTime;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import talenttrack.features.application.model.Application;
import talenttrack.features.application.repository.ApplicationRepository;
import talenttrack.features.candidate.model.Candidate;
import talenttrack.features.candidate.repository.CandidateRepository;
import talenttrack.features.job.model.Job;
import talenttrack.features.job.repository.JobRepository;
import talenttrack.shared.dto.ApplicationRequest;
import talenttrack.shared.dto.ApplicationResponse;
import talenttrack.shared.dto.PagedResponse;
import talenttrack.shared.exception.DuplicateResourceException;
import talenttrack.shared.exception.ResourceNotFoundException;
import talenttrack.shared.model.enums.ApplicationStatus;
import talenttrack.shared.model.enums.JobStatus;
import talenttrack.shared.notification.ApplicationSubmissionNotificationService;

@Service
@RequiredArgsConstructor
@Transactional
public class ApplicationService {

    private static final Logger logger = LoggerFactory.getLogger(ApplicationService.class);

    private final ApplicationRepository applicationRepository;
    private final JobRepository jobRepository;
    private final CandidateRepository candidateRepository;
    private final ApplicationSubmissionNotificationService applicationSubmissionNotificationService;

    public ApplicationResponse create(ApplicationRequest request) {
        Job job = jobRepository.findById(request.getJobId())
                .orElseThrow(() -> new ResourceNotFoundException("Job", "id", request.getJobId()));

        if (job.getStatus() != JobStatus.OPEN) {
            throw new IllegalStateException("Cannot apply — job is not open");
        }

        Candidate candidate = candidateRepository.findById(request.getCandidateId())
                .orElseThrow(() -> new ResourceNotFoundException("Candidate", "id", request.getCandidateId()));

        if (applicationRepository.existsByJobIdAndCandidateId(job.getId(), candidate.getId())) {
            throw new DuplicateResourceException("Candidate has already applied to this job");
        }

        Application application = Application.builder()
                .job(job)
                .candidate(candidate)
                .status(ApplicationStatus.APPLIED)
                .appliedAt(LocalDateTime.now())
                .build();

        Application savedApplication = applicationRepository.save(application);

        // Send application submission confirmation email
        try {
            applicationSubmissionNotificationService.sendApplicationSubmissionEmail(savedApplication);
        } catch (Exception e) {
            logger.error("[ApplicationService] Failed to send application submission email for application: {} - {}", 
                    savedApplication.getId(), e.getMessage());
            // Don't fail the application creation if email sending fails
        }

        return ApplicationResponse.fromEntity(savedApplication);
    }

    @Transactional(readOnly = true)
    public ApplicationResponse getById(Long id) {
        Application app = applicationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Application", "id", id));
        return ApplicationResponse.fromEntity(app);
    }

    @Transactional(readOnly = true)
    public List<ApplicationResponse> getByCandidate(Long candidateId) {
        return applicationRepository.findByCandidateId(candidateId).stream()
                .map(ApplicationResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ApplicationResponse> getByJob(Long jobId) {
        return applicationRepository.findByJobId(jobId).stream()
                .map(ApplicationResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ApplicationResponse> getAll() {
        return applicationRepository.findAll().stream()
                .map(ApplicationResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public PagedResponse<ApplicationResponse> getAllPaged(ApplicationStatus status, Pageable pageable) {
        org.springframework.data.domain.Page<Application> page;
        
        if (status != null) {
            page = applicationRepository.findByStatus(status, pageable);
        } else {
            page = applicationRepository.findAll(pageable);
        }
        
        return PagedResponse.from(page, ApplicationResponse::fromEntity);
    }

    @Transactional(readOnly = true)
    public List<ApplicationResponse> getRecent() {
        return applicationRepository.findTop5ByOrderByAppliedAtDesc().stream()
                .map(ApplicationResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public long countByStatus(ApplicationStatus status) {
        return applicationRepository.countByStatus(status);
    }

    public ApplicationResponse update(Long id, ApplicationRequest request) {
        Application app = applicationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Application", "id", id));

        Job job = jobRepository.findById(request.getJobId())
                .orElseThrow(() -> new ResourceNotFoundException("Job", "id", request.getJobId()));

        Candidate candidate = candidateRepository.findById(request.getCandidateId())
                .orElseThrow(() -> new ResourceNotFoundException("Candidate", "id", request.getCandidateId()));

        app.setJob(job);
        app.setCandidate(candidate);

        return ApplicationResponse.fromEntity(applicationRepository.save(app));
    }

    public ApplicationResponse updateStatus(Long id, ApplicationStatus status) {
        Application app = applicationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Application", "id", id));

        app.setStatus(status);
        Application saved = applicationRepository.save(app);

        // When a candidate is HIRED, auto-close the job position
        if (status == ApplicationStatus.HIRED) {
            Job job = app.getJob();
            job.setStatus(JobStatus.CLOSED);
            jobRepository.save(job);
        }

        return ApplicationResponse.fromEntity(saved);
    }

    public void delete(Long id) {
        Application app = applicationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Application", "id", id));
        applicationRepository.delete(app);
    }
}

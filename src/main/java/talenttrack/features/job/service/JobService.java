package talenttrack.features.job.service;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import talenttrack.features.job.model.Job;
import talenttrack.features.job.repository.JobRepository;
import talenttrack.features.job.repository.JobSpecification;
import talenttrack.features.user.model.User;
import talenttrack.features.user.repository.UserRepository;
import talenttrack.shared.dto.JobRequest;
import talenttrack.shared.dto.JobResponse;
import talenttrack.shared.dto.PagedResponse;
import talenttrack.shared.exception.ResourceNotFoundException;
import talenttrack.shared.model.enums.JobStatus;

@Service
@RequiredArgsConstructor
@Transactional
public class JobService {
    private static final Logger logger = LoggerFactory.getLogger(JobService.class);
    private final JobRepository jobRepository;
    private final UserRepository userRepository;

    public JobResponse create(JobRequest request, Long recruiterId) {
        logger.info("[JobService] Creating new job: {} by recruiter ID: {}", request.getTitle(), recruiterId);
        User recruiter = userRepository.findById(recruiterId)
                .orElseThrow(() -> {
                    logger.warn("[JobService] Job creation failed - Recruiter not found: {}", recruiterId);
                    return new ResourceNotFoundException("User", "id", recruiterId);
                });

        JobStatus jobStatus = (request.getStatus() != null) ? request.getStatus() : JobStatus.OPEN;

        Job job = Job.builder()
                .title(request.getTitle())
                .description(request.getDescription())
                .location(request.getLocation())
                .department(request.getDepartment())
                .status(jobStatus)
                .postedBy(recruiter)
                .build();

        Job savedJob = jobRepository.save(job);
        logger.info("[JobService] Job created successfully - ID: {}, Title: {}", savedJob.getId(), savedJob.getTitle());
        return JobResponse.fromEntity(savedJob);
    }

    @Transactional(readOnly = true)
    public JobResponse getById(Long id) {
        Job job = jobRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Job", "id", id));
        return JobResponse.fromEntity(job);
    }

    @Transactional(readOnly = true)
    public List<JobResponse> getAll() {
        return jobRepository.findAll().stream()
                .map(JobResponse::fromEntity)
                .toList();
    }

    /**
     * Paginated + filtered job listing.
     * All filter params are optional — pass null to skip a filter.
     */
    @Transactional(readOnly = true)
    public PagedResponse<JobResponse> getAllPaged(String keyword, JobStatus status,
                                                  String department, String location,
                                                  Long recruiterId, Pageable pageable) {
        Specification<Job> spec = Specification
                .where(JobSpecification.hasTitle(keyword))
                .and(JobSpecification.hasStatus(status))
                .and(JobSpecification.hasDepartment(department))
                .and(JobSpecification.hasLocation(location))
                .and(JobSpecification.postedBy(recruiterId));

        Page<Job> page = jobRepository.findAll(spec, pageable);
        return PagedResponse.from(page, JobResponse::fromEntity);
    }

    @Transactional(readOnly = true)
    public List<JobResponse> getByRecruiter(Long recruiterId) {
        return jobRepository.findByPostedById(recruiterId).stream()
                .map(JobResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<JobResponse> getByStatus(JobStatus status) {
        return jobRepository.findByStatus(status).stream()
                .map(JobResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<JobResponse> search(String keyword) {
        return jobRepository.findByTitleContainingIgnoreCase(keyword).stream()
                .map(JobResponse::fromEntity)
                .toList();
    }

    public JobResponse update(Long id, JobRequest request) {
        Job job = jobRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Job", "id", id));

        job.setTitle(request.getTitle());
        job.setDescription(request.getDescription());
        job.setLocation(request.getLocation());
        job.setDepartment(request.getDepartment());
        if (request.getStatus() != null) {
            job.setStatus(request.getStatus());
        }

        return JobResponse.fromEntity(jobRepository.save(job));
    }

    public JobResponse updateStatus(Long jobId, JobStatus status) {
        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Job", "id", jobId));

        job.setStatus(status);
        return JobResponse.fromEntity(jobRepository.save(job));
    }

    public void delete(Long id) {
        Job job = jobRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Job", "id", id));
        jobRepository.delete(job);
    }
}

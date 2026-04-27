package talenttrack.features.candidate.service;

import talenttrack.shared.dto.CandidateRequest;
import talenttrack.shared.dto.CandidateResponse;
import talenttrack.shared.dto.PagedResponse;
import talenttrack.shared.exception.DuplicateResourceException;
import talenttrack.shared.exception.ResourceNotFoundException;
import talenttrack.shared.notification.CandidateCreationNotificationService;
import talenttrack.features.candidate.model.Candidate;
import talenttrack.features.candidate.repository.CandidateRepository;
import talenttrack.features.candidate.repository.CandidateSpecification;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class CandidateService {
    private static final Logger logger = LoggerFactory.getLogger(CandidateService.class);
    private final CandidateRepository candidateRepository;
    private final CandidateCreationNotificationService candidateCreationNotificationService;

    public CandidateResponse create(CandidateRequest request) {
        logger.info("[CandidateService] Creating new candidate with email: {}", request.getEmail());
        if (candidateRepository.existsByEmail(request.getEmail())) {
            logger.warn("[CandidateService] Candidate creation failed - Email already exists: {}", request.getEmail());
            throw new DuplicateResourceException("Candidate already exists with email: " + request.getEmail());
        }

        Candidate candidate = Candidate.builder()
                .fullName(request.getFullName())
                .email(request.getEmail())
                .phone(request.getPhone())
                .resumeUrl(request.getResumeUrl())
                .skills(request.getSkills())
                .build();

        Candidate savedCandidate = candidateRepository.save(candidate);
        logger.info("[CandidateService] Candidate created successfully - ID: {}, Email: {}", savedCandidate.getId(), savedCandidate.getEmail());

        // Send candidate creation confirmation email
        try {
            candidateCreationNotificationService.sendCandidateCreationEmail(savedCandidate);
        } catch (Exception e) {
            logger.error("[CandidateService] Failed to send candidate creation email for: {} - {}", savedCandidate.getEmail(), e.getMessage());
            // Don't fail the candidate creation if email sending fails
        }

        return CandidateResponse.fromEntity(savedCandidate);
    }

    @Transactional(readOnly = true)
    public CandidateResponse getById(Long id) {
        Candidate candidate = candidateRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Candidate", "id", id));
        return CandidateResponse.fromEntity(candidate);
    }

    @Transactional(readOnly = true)
    public List<CandidateResponse> getAll() {
        return candidateRepository.findAll().stream()
                .map(CandidateResponse::fromEntity)
                .toList();
    }

    /**
     * Paginated + filtered candidate listing.
     * All filter params are optional — pass null to skip a filter.
     */
    @Transactional(readOnly = true)
    public PagedResponse<CandidateResponse> getAllPaged(String name, String email,
                                                        String skill, Pageable pageable) {
        Specification<Candidate> spec = Specification
                .where(CandidateSpecification.hasName(name))
                .and(CandidateSpecification.hasEmail(email))
                .and(CandidateSpecification.hasSkill(skill));

        Page<Candidate> page = candidateRepository.findAll(spec, pageable);
        return PagedResponse.from(page, CandidateResponse::fromEntity);
    }

    public CandidateResponse update(Long id, CandidateRequest request) {
        Candidate candidate = candidateRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Candidate", "id", id));

        candidate.setFullName(request.getFullName());
        candidate.setEmail(request.getEmail());
        candidate.setPhone(request.getPhone());
        candidate.setResumeUrl(request.getResumeUrl());
        candidate.setSkills(request.getSkills());

        return CandidateResponse.fromEntity(candidateRepository.save(candidate));
    }

    public void delete(Long id) {
        Candidate candidate = candidateRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Candidate", "id", id));
        candidateRepository.delete(candidate);
    }
}

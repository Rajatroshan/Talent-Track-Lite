package talenttrack.features.candidate.controller;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import talenttrack.features.candidate.service.CandidateService;
import talenttrack.shared.dto.CandidateRequest;
import talenttrack.shared.dto.CandidateResponse;
import talenttrack.shared.dto.PagedResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/candidates")
@RequiredArgsConstructor
@Tag(name = "Candidates", description = "Candidate profile management")
public class CandidateController {
    private static final Logger logger = LoggerFactory.getLogger(CandidateController.class);
    private final CandidateService candidateService;

    @PostMapping
    @Operation(summary = "Create a candidate", description = "Registers a new candidate profile. Requires ADMIN or RECRUITER role.")
    public ResponseEntity<CandidateResponse> create(@Valid @RequestBody CandidateRequest request) {
        logger.info("[CandidateController] POST /api/candidates - Creating new candidate: {}", request.getEmail());
        CandidateResponse response = candidateService.create(request);
        logger.info("[CandidateController] Candidate created successfully - ID: {}, Name: {}", response.getId(), response.getFullName());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    @Operation(summary = "List candidates (paginated + filtered)",
               description = "Returns a paginated list of candidates. All filter parameters are optional.")
    public ResponseEntity<PagedResponse<CandidateResponse>> getAll(
            @Parameter(description = "Search by candidate name") @RequestParam(required = false) String name,
            @Parameter(description = "Search by email") @RequestParam(required = false) String email,
            @Parameter(description = "Search by skill keyword") @RequestParam(required = false) String skill,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "DESC") String direction) {

        logger.debug("[CandidateController] GET /api/candidates - Listing candidates (page: {}, size: {}, filters: name={}, email={}, skill={})", page, size, name, email, skill);
        Sort sort = Sort.by(Sort.Direction.fromString(direction), sortBy);
        Pageable pageable = PageRequest.of(page, size, sort);
        PagedResponse<CandidateResponse> response = candidateService.getAllPaged(name, email, skill, pageable);
        logger.debug("[CandidateController] Retrieved {} candidates", response.getTotalElements());
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get candidate by ID")
    public ResponseEntity<CandidateResponse> getById(@PathVariable Long id) {
        logger.debug("[CandidateController] GET /api/candidates/{} - Fetching candidate details", id);
        CandidateResponse response = candidateService.getById(id);
        logger.debug("[CandidateController] Candidate retrieved - Name: {}, Email: {}", response.getFullName(), response.getEmail());
        return ResponseEntity.ok(response);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update candidate", description = "Updates an existing candidate profile. Requires ADMIN or RECRUITER role.")
    public ResponseEntity<CandidateResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody CandidateRequest request) {
        return ResponseEntity.ok(candidateService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete candidate", description = "Permanently deletes a candidate profile. Requires ADMIN role.")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        candidateService.delete(id);
        return ResponseEntity.noContent().build();
    }
}

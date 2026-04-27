package talenttrack.features.application.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import talenttrack.features.application.service.ApplicationService;
import talenttrack.shared.dto.ApplicationRequest;
import talenttrack.shared.exception.DuplicateResourceException;

@ExtendWith(MockitoExtension.class)
class ApplicationWebControllerTest {

    @InjectMocks
    private ApplicationWebController applicationWebController;

    @Mock
    private ApplicationService applicationService;

    @Test
    void shouldRedirectBackToFormWithFlashErrorWhenApplicationAlreadyExists() throws Exception {
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(applicationWebController).build();
        when(applicationService.create(any(ApplicationRequest.class)))
                .thenThrow(new DuplicateResourceException("Candidate has already applied to this job"));

        mockMvc.perform(post("/applications/new")
                        .param("candidateId", "1")
                        .param("jobId", "2"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/applications/new"))
                .andExpect(flash().attribute("error", "Candidate has already applied to this job."));
    }
}

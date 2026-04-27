package talenttrack.features.candidate.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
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

import talenttrack.features.candidate.service.CandidateService;

@ExtendWith(MockitoExtension.class)
class CandidateWebControllerTest {

    @InjectMocks
    private CandidateWebController candidateWebController;

    @Mock
    private CandidateService candidateService;

    @Test
    void shouldRedirectBackToFormWithFlashErrorWhenCandidateCreateFails() throws Exception {
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(candidateWebController).build();
        doThrow(new RuntimeException("boom")).when(candidateService).create(any());

        mockMvc.perform(post("/candidates/new")
                        .param("fullName", "Alex Thompson")
                        .param("email", "alex@example.com"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/candidates/new"))
                .andExpect(flash().attribute("error", "Failed to create candidate. Please try again."));
    }
}

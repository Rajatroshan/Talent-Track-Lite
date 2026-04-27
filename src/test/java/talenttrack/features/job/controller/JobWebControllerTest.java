package talenttrack.features.job.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import talenttrack.features.job.service.JobService;
import talenttrack.features.user.model.User;
import talenttrack.features.user.repository.UserRepository;
import talenttrack.shared.dto.JobRequest;

@ExtendWith(MockitoExtension.class)
class JobWebControllerTest {

    @InjectMocks
    private JobWebController jobWebController;

    @Mock
    private JobService jobService;

    @Mock
    private UserRepository userRepository;

    @Test
    void shouldRedirectToLoginWhenJobCreateHasNoAuth() throws Exception {
        var mockMvc = org.springframework.test.web.servlet.setup.MockMvcBuilders
            .standaloneSetup(jobWebController)
            .build();

        mockMvc.perform(post("/jobs/new")
                        .param("title", "Senior Frontend Developer"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"))
                .andExpect(flash().attribute("error", "Please login to create a job."));
    }

    @Test
    void shouldRedirectBackToFormWithFlashErrorWhenJobCreateFails() throws Exception {
        var mockMvc = org.springframework.test.web.servlet.setup.MockMvcBuilders
            .standaloneSetup(jobWebController)
            .build();

        Authentication auth = new UsernamePasswordAuthenticationToken(
                "recruiter@talenttrack.com",
                "password",
                java.util.List.of(new SimpleGrantedAuthority("ROLE_RECRUITER")));

        User user = new User();
        user.setId(7L);
        user.setEmail("recruiter@talenttrack.com");
        when(userRepository.findByEmail("recruiter@talenttrack.com")).thenReturn(Optional.of(user));
        when(jobService.create(any(JobRequest.class), any())).thenThrow(new RuntimeException("boom"));

        mockMvc.perform(post("/jobs/new")
                        .principal(auth)
                        .param("title", "Senior Frontend Developer"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/jobs/new"))
                .andExpect(flash().attribute("error", "Failed to create job. Please try again."));
    }
}

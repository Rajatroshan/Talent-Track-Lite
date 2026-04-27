package talenttrack.features.user.controller;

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

import talenttrack.features.user.service.UserService;

@ExtendWith(MockitoExtension.class)
class UserWebControllerTest {

    @InjectMocks
    private UserWebController userWebController;

    @Mock
    private UserService userService;

    @Test
    void shouldRedirectBackToFormWithFlashErrorWhenUserCreateFails() throws Exception {
        var mockMvc = org.springframework.test.web.servlet.setup.MockMvcBuilders
                .standaloneSetup(userWebController)
                .build();

        doThrow(new RuntimeException("boom")).when(userService).createUser(any());

        mockMvc.perform(post("/users/new")
                        .param("fullName", "Admin User")
                        .param("email", "admin@example.com")
                        .param("role", "ADMIN"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/users/new"))
                .andExpect(flash().attribute("error", "Failed to create user. Please try again."));
    }
}

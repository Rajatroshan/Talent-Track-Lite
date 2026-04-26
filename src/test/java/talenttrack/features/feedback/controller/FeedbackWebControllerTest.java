package talenttrack.features.feedback.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

import talenttrack.features.feedback.service.FeedbackService;
import talenttrack.features.user.model.User;
import talenttrack.features.user.repository.UserRepository;
import talenttrack.shared.dto.FeedbackRequest;

@ExtendWith(MockitoExtension.class)
class FeedbackWebControllerTest {

    @InjectMocks
    private FeedbackWebController feedbackWebController;

    @Mock
    private FeedbackService feedbackService;

    @Mock
    private UserRepository userRepository;

    @Test
    void shouldRedirectToLoginWhenFeedbackSubmitHasNoAuth() {
        FeedbackRequest request = new FeedbackRequest();
        request.setInterviewId(1L);
        request.setRating(5);
        request.setVerdict(talenttrack.shared.model.enums.FeedbackVerdict.YES);
        request.setComments("Looks good");

        RedirectAttributesModelMap ra = new RedirectAttributesModelMap();

        String result = feedbackWebController.submitFeedback(request, null, ra);

        assertEquals("redirect:/login", result);
        assertEquals("Please login to submit feedback.", ra.getFlashAttributes().get("error"));
    }

    @Test
    void shouldRedirectBackToFormWithFlashErrorWhenFeedbackSubmitFails() {
        Authentication auth = new UsernamePasswordAuthenticationToken(
                "interviewer@talenttrack.com",
                "password",
                List.of(new SimpleGrantedAuthority("ROLE_INTERVIEWER")));

        User user = new User();
        user.setId(9L);
        user.setEmail("interviewer@talenttrack.com");
        when(userRepository.findByEmail("interviewer@talenttrack.com")).thenReturn(Optional.of(user));
        when(feedbackService.create(any(FeedbackRequest.class), any())).thenThrow(new RuntimeException("boom"));

        FeedbackRequest request = new FeedbackRequest();
        request.setInterviewId(1L);
        request.setRating(5);
        request.setVerdict(talenttrack.shared.model.enums.FeedbackVerdict.YES);
        request.setComments("Looks good");

        RedirectAttributesModelMap ra = new RedirectAttributesModelMap();

        String result = feedbackWebController.submitFeedback(request, auth, ra);

        assertEquals("redirect:/feedback/new", result);
        assertEquals("Failed to submit feedback. Please try again.", ra.getFlashAttributes().get("error"));
    }
}

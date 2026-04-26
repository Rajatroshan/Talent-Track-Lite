package talenttrack.shared.exception;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.servlet.view.InternalResourceViewResolver;

import talenttrack.features.feedback.controller.FeedbackWebController;
import talenttrack.features.feedback.service.FeedbackService;
import talenttrack.features.interview.service.InterviewService;
import talenttrack.features.user.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class MvcExceptionHandlerTest {

    private MockMvc mockMvc;

    @InjectMocks
    private FeedbackWebController feedbackWebController;

    @Mock
    private FeedbackService feedbackService;

    @Mock
    private InterviewService interviewService;

    @Mock
    private UserRepository userRepository;

    @BeforeEach
    void setUp() {
        InternalResourceViewResolver viewResolver = new InternalResourceViewResolver();
        viewResolver.setPrefix("/WEB-INF/views/");
        viewResolver.setSuffix(".jsp");

        mockMvc = MockMvcBuilders.standaloneSetup(feedbackWebController)
                .setControllerAdvice(new MvcExceptionHandler())
                .setViewResolvers(viewResolver)
                .build();
    }

    @Test
    void shouldRenderErrorPageWhenFeedbackListingFails() throws Exception {
        when(feedbackService.getAllPaged(any()))
                .thenThrow(new RuntimeException("database is down"));

        mockMvc.perform(get("/feedback"))
                .andExpect(status().isInternalServerError())
                .andExpect(view().name("layouts/main"))
                .andExpect(model().attribute("pageTitle", "Error — TalentTrack Lite"))
                .andExpect(model().attribute("contentFragment", "pages/error :: content"))
                .andExpect(model().attribute("errorMessage", "Something went wrong while processing your request. Please try again."));
    }

    @Test
    void shouldExposeFriendlyErrorViewForNotFound() {
        var request = new org.springframework.mock.web.MockHttpServletRequest("GET", "/jobs/999");
        var response = new org.springframework.mock.web.MockHttpServletResponse();
        var handler = new MvcExceptionHandler();

        var modelAndView = handler.handleNotFound(
                new ResourceNotFoundException("Job", "id", 999L),
                request,
                response);

        org.junit.jupiter.api.Assertions.assertEquals(404, response.getStatus());
        org.junit.jupiter.api.Assertions.assertEquals("layouts/main", modelAndView.getViewName());
        org.junit.jupiter.api.Assertions.assertEquals("pages/error :: content", modelAndView.getModel().get("contentFragment"));
        org.junit.jupiter.api.Assertions.assertEquals("The requested resource could not be found.", modelAndView.getModel().get("errorMessage"));
    }

    @Test
    void shouldExposeFriendlyErrorViewForBadRequest() {
        var request = new org.springframework.mock.web.MockHttpServletRequest("POST", "/feedback/new");
        var response = new org.springframework.mock.web.MockHttpServletResponse();
        var handler = new MvcExceptionHandler();

        var modelAndView = handler.handleBadRequest(
                new IllegalStateException("invalid state"),
                request,
                response);

        org.junit.jupiter.api.Assertions.assertEquals(400, response.getStatus());
        org.junit.jupiter.api.Assertions.assertEquals("layouts/main", modelAndView.getViewName());
        org.junit.jupiter.api.Assertions.assertEquals("pages/error :: content", modelAndView.getModel().get("contentFragment"));
        org.junit.jupiter.api.Assertions.assertEquals("We could not process your request. Please verify your input and try again.", modelAndView.getModel().get("errorMessage"));
    }
}

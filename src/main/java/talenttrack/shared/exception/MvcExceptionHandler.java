package talenttrack.shared.exception;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.ModelAndView;
import talenttrack.features.application.controller.ApplicationWebController;
import talenttrack.features.auth.controller.AuthWebController;
import talenttrack.features.candidate.controller.CandidateWebController;
import talenttrack.features.dashboard.controller.DashboardWebController;
import talenttrack.features.feedback.controller.FeedbackWebController;
import talenttrack.features.interview.controller.InterviewWebController;
import talenttrack.features.job.controller.JobWebController;
import talenttrack.features.user.controller.UserWebController;

@ControllerAdvice(assignableTypes = {
        ApplicationWebController.class,
        AuthWebController.class,
        CandidateWebController.class,
        DashboardWebController.class,
        FeedbackWebController.class,
        InterviewWebController.class,
        JobWebController.class,
        UserWebController.class
})
public class MvcExceptionHandler {
    private static final Logger logger = LoggerFactory.getLogger(MvcExceptionHandler.class);

    @ExceptionHandler(ResourceNotFoundException.class)
    public ModelAndView handleNotFound(ResourceNotFoundException ex,
                                       HttpServletRequest request,
                                       HttpServletResponse response) {
        logger.warn("[MvcExceptionHandler] Resource not found at {}: {}", request.getRequestURI(), ex.getMessage());
        return buildErrorView(response, HttpStatus.NOT_FOUND,
                "The requested resource could not be found.");
    }

    @ExceptionHandler({DuplicateResourceException.class, IllegalStateException.class, IllegalArgumentException.class})
    public ModelAndView handleBadRequest(Exception ex,
                                         HttpServletRequest request,
                                         HttpServletResponse response) {
        logger.warn("[MvcExceptionHandler] Invalid request at {}: {}", request.getRequestURI(), ex.getMessage());
        return buildErrorView(response, HttpStatus.BAD_REQUEST,
                "We could not process your request. Please verify your input and try again.");
    }

    @ExceptionHandler(Exception.class)
    public ModelAndView handleGeneric(Exception ex,
                                      HttpServletRequest request,
                                      HttpServletResponse response) {
        logger.error("[MvcExceptionHandler] Unexpected error at {}", request.getRequestURI(), ex);
        return buildErrorView(response, HttpStatus.INTERNAL_SERVER_ERROR,
                "Something went wrong while processing your request. Please try again.");
    }

    private ModelAndView buildErrorView(HttpServletResponse response,
                                        HttpStatus status,
                                        String message) {
        response.setStatus(status.value());

        ModelAndView mv = new ModelAndView("layouts/main");
        mv.addObject("pageTitle", "Error — TalentTrack Lite");
        mv.addObject("contentFragment", "pages/error :: content");
        mv.addObject("errorMessage", message);
        return mv;
    }
}

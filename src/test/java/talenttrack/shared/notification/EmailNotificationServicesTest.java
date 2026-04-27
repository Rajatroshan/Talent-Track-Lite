package talenttrack.shared.notification;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import talenttrack.shared.dto.EmailRequest;
import talenttrack.shared.model.EmailNotificationLog;
import talenttrack.shared.model.enums.EmailStatus;
import talenttrack.shared.model.enums.NotificationType;
import talenttrack.shared.service.EmailService;
import talenttrack.features.user.model.User;
import talenttrack.features.auth.model.AppRole;
import talenttrack.features.candidate.model.Candidate;
import talenttrack.features.application.model.Application;
import talenttrack.features.job.model.Job;
import talenttrack.features.interview.model.Interview;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit tests for the Email Notification System.
 * Tests core notification service functionality without requiring SMTP connection.
 */
public class EmailNotificationServicesTest {

    @Mock
    private EmailService emailService;

    @InjectMocks
    private UserRegistrationNotificationService userRegistrationNotificationService;

    @InjectMocks
    private CandidateCreationNotificationService candidateCreationNotificationService;

    @InjectMocks
    private ApplicationSubmissionNotificationService applicationSubmissionNotificationService;

    @InjectMocks
    private InterviewNotificationService interviewNotificationService;

    private AppRole recruiterRole;
    private User testUser;
    private Candidate testCandidate;
    private Job testJob;
    private Application testApplication;
    private Interview testInterview;

    @BeforeEach
    public void setUp() {
        MockitoAnnotations.openMocks(this);

        // Initialize test data
        recruiterRole = new AppRole();
        recruiterRole.setId(1L);
        recruiterRole.setName("RECRUITER");

        testUser = new User();
        testUser.setId(1L);
        testUser.setFullName("John Recruiter");
        testUser.setEmail("john@example.com");
        testUser.setPassword("encrypted_password");
        testUser.setRole(recruiterRole);

        testCandidate = new Candidate();
        testCandidate.setId(1L);
        testCandidate.setFullName("Jane Candidate");
        testCandidate.setEmail("jane@example.com");
        testCandidate.setPhone("+1-234-567-8901");
        testCandidate.setSkills("Java, Spring, React");

        testJob = new Job();
        testJob.setId(1L);
        testJob.setTitle("Senior Software Engineer");
        testJob.setDescription("We are looking for an experienced software engineer...");
        testJob.setDepartment("Engineering");

        testApplication = new Application();
        testApplication.setId(1L);
        testApplication.setJob(testJob);
        testApplication.setCandidate(testCandidate);
        testApplication.setStatus(talenttrack.shared.model.enums.ApplicationStatus.APPLIED);
        testApplication.setAppliedAt(LocalDateTime.now());

        User interviewer = new User();
        interviewer.setId(2L);
        interviewer.setFullName("Bob Interviewer");
        interviewer.setEmail("bob@example.com");
        interviewer.setRole(recruiterRole);

        testInterview = new Interview();
        testInterview.setId(1L);
        testInterview.setApplication(testApplication);
        testInterview.setInterviewer(interviewer);
        testInterview.setScheduledAt(LocalDateTime.now().plusDays(5));
        testInterview.setRound(1);
        testInterview.setStatus(talenttrack.shared.model.enums.InterviewStatus.SCHEDULED);
        testInterview.setGoogleMeetLink("https://meet.google.com/abc-defg-hij");
    }

    // ======================== User Registration Tests ========================

    @Test
    public void testSendRegistrationEmail_Success() {
        // Arrange
        String plainPassword = "TempPassword123!";
        EmailNotificationLog mockLog = new EmailNotificationLog();
        mockLog.setId(1L);
        mockLog.setEmailStatus(EmailStatus.SENT);
        when(emailService.sendEmail(any(EmailRequest.class))).thenReturn(mockLog);

        // Act
        EmailNotificationLog result = userRegistrationNotificationService.sendRegistrationEmail(testUser, plainPassword);

        // Assert
        assertNotNull(result);
        assertEquals(EmailStatus.SENT, result.getEmailStatus());

        // Verify email service was called with correct parameters
        ArgumentCaptor<EmailRequest> captor = ArgumentCaptor.forClass(EmailRequest.class);
        verify(emailService).sendEmail(captor.capture());

        EmailRequest sentRequest = captor.getValue();
        assertEquals(testUser.getEmail(), sentRequest.getRecipientEmail());
        assertEquals(NotificationType.USER_REGISTRATION, sentRequest.getNotificationType());
        assertTrue(sentRequest.getTemplateVariables().containsKey("userId"));
        assertTrue(sentRequest.getTemplateVariables().containsKey("password"));
    }

    @Test
    public void testSendRegistrationEmail_IncludesLoginLink() {
        // Arrange
        String plainPassword = "TempPassword123!";
        when(emailService.sendEmail(any(EmailRequest.class))).thenReturn(new EmailNotificationLog());

        // Act
        userRegistrationNotificationService.sendRegistrationEmail(testUser, plainPassword);

        // Assert
        ArgumentCaptor<EmailRequest> captor = ArgumentCaptor.forClass(EmailRequest.class);
        verify(emailService).sendEmail(captor.capture());

        EmailRequest sentRequest = captor.getValue();
        assertTrue(sentRequest.getTemplateVariables().containsKey("loginUrl"));
        assertNotNull(sentRequest.getTemplateVariables().get("loginUrl"));
    }

    @Test
    public void testSendAdminWelcomeEmail_HasAdminFlag() {
        // Arrange
        String plainPassword = "AdminPass123!";
        when(emailService.sendEmail(any(EmailRequest.class))).thenReturn(new EmailNotificationLog());

        // Act
        userRegistrationNotificationService.sendAdminWelcomeEmail(testUser, plainPassword);

        // Assert
        ArgumentCaptor<EmailRequest> captor = ArgumentCaptor.forClass(EmailRequest.class);
        verify(emailService).sendEmail(captor.capture());

        EmailRequest sentRequest = captor.getValue();
        assertEquals("Administrator", sentRequest.getTemplateVariables().get("role"));
    }

    // ======================== Candidate Creation Tests ========================

    @Test
    public void testSendCandidateCreationEmail_Success() {
        // Arrange
        EmailNotificationLog mockLog = new EmailNotificationLog();
        mockLog.setId(1L);
        mockLog.setEmailStatus(EmailStatus.SENT);
        when(emailService.sendEmail(any(EmailRequest.class))).thenReturn(mockLog);

        // Act
        EmailNotificationLog result = candidateCreationNotificationService.sendCandidateCreationEmail(testCandidate);

        // Assert
        assertNotNull(result);
        assertEquals(EmailStatus.SENT, result.getEmailStatus());

        // Verify email was sent with correct details
        ArgumentCaptor<EmailRequest> captor = ArgumentCaptor.forClass(EmailRequest.class);
        verify(emailService).sendEmail(captor.capture());

        EmailRequest sentRequest = captor.getValue();
        assertEquals(testCandidate.getEmail(), sentRequest.getRecipientEmail());
        assertEquals(NotificationType.CANDIDATE_CREATED, sentRequest.getNotificationType());
        assertEquals(testCandidate.getFullName(), sentRequest.getTemplateVariables().get("candidateName"));
    }

    @Test
    public void testSendCandidateCreationEmail_IncludesCandidateDetails() {
        // Arrange
        when(emailService.sendEmail(any(EmailRequest.class))).thenReturn(new EmailNotificationLog());

        // Act
        candidateCreationNotificationService.sendCandidateCreationEmail(testCandidate);

        // Assert
        ArgumentCaptor<EmailRequest> captor = ArgumentCaptor.forClass(EmailRequest.class);
        verify(emailService).sendEmail(captor.capture());

        EmailRequest sentRequest = captor.getValue();
        Map<String, Object> vars = sentRequest.getTemplateVariables();
        assertTrue(vars.containsKey("candidateEmail"));
        assertTrue(vars.containsKey("candidatePhone"));
        assertTrue(vars.containsKey("candidateSkills"));
    }

    // ======================== Application Submission Tests ========================

    @Test
    public void testSendApplicationSubmissionEmail_Success() {
        // Arrange
        EmailNotificationLog mockLog = new EmailNotificationLog();
        mockLog.setId(1L);
        mockLog.setEmailStatus(EmailStatus.SENT);
        when(emailService.sendEmail(any(EmailRequest.class))).thenReturn(mockLog);

        // Act
        EmailNotificationLog result = applicationSubmissionNotificationService.sendApplicationSubmissionEmail(testApplication);

        // Assert
        assertNotNull(result);
        assertEquals(EmailStatus.SENT, result.getEmailStatus());

        // Verify email service was called
        ArgumentCaptor<EmailRequest> captor = ArgumentCaptor.forClass(EmailRequest.class);
        verify(emailService).sendEmail(captor.capture());

        EmailRequest sentRequest = captor.getValue();
        assertEquals(testCandidate.getEmail(), sentRequest.getRecipientEmail());
        assertEquals(NotificationType.APPLICATION_SUBMITTED, sentRequest.getNotificationType());
    }

    @Test
    public void testSendApplicationSubmissionEmail_IncludesJobDetails() {
        // Arrange
        when(emailService.sendEmail(any(EmailRequest.class))).thenReturn(new EmailNotificationLog());

        // Act
        applicationSubmissionNotificationService.sendApplicationSubmissionEmail(testApplication);

        // Assert
        ArgumentCaptor<EmailRequest> captor = ArgumentCaptor.forClass(EmailRequest.class);
        verify(emailService).sendEmail(captor.capture());

        EmailRequest sentRequest = captor.getValue();
        Map<String, Object> vars = sentRequest.getTemplateVariables();
        assertEquals(testJob.getTitle(), vars.get("jobTitle"));
        assertEquals(testJob.getDepartment(), vars.get("jobDepartment"));
    }

    // ======================== Interview Notification Tests ========================

    @Test
    public void testSendInterviewScheduledEmails_SendsToBoParties() {
        // Arrange
        EmailNotificationLog mockLog = new EmailNotificationLog();
        mockLog.setId(1L);
        mockLog.setEmailStatus(EmailStatus.SENT);
        when(emailService.sendEmail(any(EmailRequest.class))).thenReturn(mockLog);

        // Act
        var logs = interviewNotificationService.sendInterviewScheduledEmails(testInterview);

        // Assert
        assertEquals(2, logs.size()); // One for candidate, one for interviewer
        verify(emailService, times(2)).sendEmail(any(EmailRequest.class));
    }

    @Test
    public void testSendInterviewScheduledEmails_IncludesGoogleMeetLink() {
        // Arrange
        when(emailService.sendEmail(any(EmailRequest.class))).thenReturn(new EmailNotificationLog());

        // Act
        interviewNotificationService.sendInterviewScheduledEmails(testInterview);

        // Assert
        ArgumentCaptor<EmailRequest> captor = ArgumentCaptor.forClass(EmailRequest.class);
        verify(emailService, times(2)).sendEmail(captor.capture());

        // Check both emails include Google Meet link
        for (EmailRequest request : captor.getAllValues()) {
            assertNotNull(request.getTemplateVariables().get("googleMeetLink"));
            assertEquals("https://meet.google.com/abc-defg-hij", 
                    request.getTemplateVariables().get("googleMeetLink"));
        }
    }

    @Test
    public void testSendInterviewScheduledEmails_CandidateReceivesCorrectInfo() {
        // Arrange
        when(emailService.sendEmail(any(EmailRequest.class))).thenReturn(new EmailNotificationLog());

        // Act
        interviewNotificationService.sendInterviewScheduledEmails(testInterview);

        // Assert
        ArgumentCaptor<EmailRequest> captor = ArgumentCaptor.forClass(EmailRequest.class);
        verify(emailService, times(2)).sendEmail(captor.capture());

        // Find candidate email
        EmailRequest candidateEmail = captor.getAllValues().get(0);
        assertEquals(testCandidate.getEmail(), candidateEmail.getRecipientEmail());
        assertEquals(testCandidate.getFullName(), candidateEmail.getTemplateVariables().get("candidateName"));
    }

    @Test
    public void testSendInterviewScheduledEmails_InterviewerReceivesCorrectInfo() {
        // Arrange
        when(emailService.sendEmail(any(EmailRequest.class))).thenReturn(new EmailNotificationLog());

        // Act
        interviewNotificationService.sendInterviewScheduledEmails(testInterview);

        // Assert
        ArgumentCaptor<EmailRequest> captor = ArgumentCaptor.forClass(EmailRequest.class);
        verify(emailService, times(2)).sendEmail(captor.capture());

        // Find interviewer email
        EmailRequest interviewerEmail = captor.getAllValues().get(1);
        assertEquals(testInterview.getInterviewer().getEmail(), interviewerEmail.getRecipientEmail());
        assertEquals(testCandidate.getFullName(), interviewerEmail.getTemplateVariables().get("candidateName"));
    }

    @Test
    public void testSendInterviewUpdatedEmails_TrackChanges() {
        // Arrange
        Map<String, Map<String, String>> changedFields = new HashMap<>();
        Map<String, String> dateChange = new HashMap<>();
        dateChange.put("old", "2024-05-15T14:00:00");
        dateChange.put("new", "2024-05-16T10:00:00");
        changedFields.put("Interview Date & Time", dateChange);

        when(emailService.sendEmail(any(EmailRequest.class))).thenReturn(new EmailNotificationLog());

        // Act
        var logs = interviewNotificationService.sendInterviewUpdatedEmails(testInterview, changedFields);

        // Assert
        assertEquals(2, logs.size()); // One for candidate, one for interviewer
        verify(emailService, times(2)).sendEmail(any(EmailRequest.class));

        ArgumentCaptor<EmailRequest> captor = ArgumentCaptor.forClass(EmailRequest.class);
        verify(emailService, times(2)).sendEmail(captor.capture());

        // Verify changed fields are included
        for (EmailRequest request : captor.getAllValues()) {
            assertNotNull(request.getTemplateVariables().get("changedFields"));
        }
    }

    @Test
    public void testSendInterviewUpdatedEmails_IncludesNewGoogleMeetLink() {
        // Arrange
        Map<String, Map<String, String>> changedFields = new HashMap<>();
        Map<String, String> linkChange = new HashMap<>();
        linkChange.put("old", "https://meet.google.com/old-link");
        linkChange.put("new", "https://meet.google.com/new-link");
        changedFields.put("Google Meet Link", linkChange);

        when(emailService.sendEmail(any(EmailRequest.class))).thenReturn(new EmailNotificationLog());

        // Act
        interviewNotificationService.sendInterviewUpdatedEmails(testInterview, changedFields);

        // Assert
        ArgumentCaptor<EmailRequest> captor = ArgumentCaptor.forClass(EmailRequest.class);
        verify(emailService, times(2)).sendEmail(captor.capture());

        // Verify new Google Meet link is included
        for (EmailRequest request : captor.getAllValues()) {
            assertEquals(testInterview.getGoogleMeetLink(), 
                    request.getTemplateVariables().get("googleMeetLink"));
        }
    }

    @Test
    public void testSendInterviewCancelledEmails_SendsToBoParties() {
        // Arrange
        when(emailService.sendEmail(any(EmailRequest.class))).thenReturn(new EmailNotificationLog());

        // Act
        var logs = interviewNotificationService.sendInterviewCancelledEmails(testInterview, "Schedule conflict");

        // Assert
        assertEquals(2, logs.size()); // One for candidate, one for interviewer
        verify(emailService, times(2)).sendEmail(any(EmailRequest.class));
    }

    // ======================== Edge Cases & Error Handling ========================

    @Test
    public void testEmailNotificationWithNullOptionalFields() {
        // Arrange - candidate with minimal info
        Candidate minimalCandidate = new Candidate();
        minimalCandidate.setId(2L);
        minimalCandidate.setFullName("Minimal Candidate");
        minimalCandidate.setEmail("minimal@example.com");
        minimalCandidate.setPhone(null);  // Null phone
        minimalCandidate.setSkills(null); // Null skills

        when(emailService.sendEmail(any(EmailRequest.class))).thenReturn(new EmailNotificationLog());

        // Act & Assert - should not throw exception
        assertDoesNotThrow(() -> {
            candidateCreationNotificationService.sendCandidateCreationEmail(minimalCandidate);
        });

        verify(emailService).sendEmail(any(EmailRequest.class));
    }

    @Test
    public void testEmailNotificationWithSpecialCharacters() {
        // Arrange - user with special characters in name
        User specialUser = new User();
        specialUser.setId(3L);
        specialUser.setFullName("José María García");
        specialUser.setEmail("jose@example.com");
        specialUser.setRole(recruiterRole);

        when(emailService.sendEmail(any(EmailRequest.class))).thenReturn(new EmailNotificationLog());

        // Act & Assert - should handle special characters
        assertDoesNotThrow(() -> {
            userRegistrationNotificationService.sendRegistrationEmail(specialUser, "Pass123!");
        });

        ArgumentCaptor<EmailRequest> captor = ArgumentCaptor.forClass(EmailRequest.class);
        verify(emailService).sendEmail(captor.capture());

        EmailRequest sentRequest = captor.getValue();
        assertEquals("José María García", sentRequest.getTemplateVariables().get("name"));
    }

    @Test
    public void testEmailServiceFailureHandling() {
        // Arrange - email service throws exception
        when(emailService.sendEmail(any(EmailRequest.class)))
                .thenThrow(new RuntimeException("SMTP connection failed"));

        // Act & Assert - should throw RuntimeException
        assertThrows(RuntimeException.class, () -> {
            userRegistrationNotificationService.sendRegistrationEmail(testUser, "Pass123!");
        });
    }

    @Test
    public void testAsyncEmailProcessing() {
        // Arrange
        when(emailService.sendEmail(any(EmailRequest.class))).thenReturn(new EmailNotificationLog());

        // Act
        userRegistrationNotificationService.sendRegistrationEmail(testUser, "Pass123!");

        // Assert - verify async flag is set
        ArgumentCaptor<EmailRequest> captor = ArgumentCaptor.forClass(EmailRequest.class);
        verify(emailService).sendEmail(captor.capture());

        EmailRequest sentRequest = captor.getValue();
        assertTrue(sentRequest.isAsync(), "Emails should be sent asynchronously");
    }

    @Test
    public void testEmailPriority() {
        // Arrange
        when(emailService.sendEmail(any(EmailRequest.class))).thenReturn(new EmailNotificationLog());

        // Act
        userRegistrationNotificationService.sendRegistrationEmail(testUser, "Pass123!");

        // Assert - verify high priority for registration
        ArgumentCaptor<EmailRequest> captor = ArgumentCaptor.forClass(EmailRequest.class);
        verify(emailService).sendEmail(captor.capture());

        EmailRequest sentRequest = captor.getValue();
        assertEquals(10, sentRequest.getPriority(), "Registration emails should have highest priority");
    }

    @Test
    public void testEmailRelatedEntityReference() {
        // Arrange
        when(emailService.sendEmail(any(EmailRequest.class))).thenReturn(new EmailNotificationLog());

        // Act
        userRegistrationNotificationService.sendRegistrationEmail(testUser, "Pass123!");

        // Assert - verify entity reference for tracking
        ArgumentCaptor<EmailRequest> captor = ArgumentCaptor.forClass(EmailRequest.class);
        verify(emailService).sendEmail(captor.capture());

        EmailRequest sentRequest = captor.getValue();
        assertEquals("user:1", sentRequest.getRelatedEntityRef());
    }
}

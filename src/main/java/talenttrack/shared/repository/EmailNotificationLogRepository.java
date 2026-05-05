package talenttrack.shared.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import talenttrack.shared.model.EmailNotificationLog;
import talenttrack.shared.model.enums.EmailStatus;
import talenttrack.shared.model.enums.NotificationType;


 // Repository for EmailNotificationLog entity.
 
@Repository
public interface EmailNotificationLogRepository extends JpaRepository<EmailNotificationLog, Long> {

    
    List<EmailNotificationLog> findByRecipientEmail(String recipientEmail);

    
    List<EmailNotificationLog> findByNotificationType(NotificationType notificationType);

   
    List<EmailNotificationLog> findByEmailStatus(EmailStatus emailStatus);

    // Find all failed emails that can be retried.
     
    @Query("SELECT e FROM EmailNotificationLog e WHERE e.emailStatus = talenttrack.shared.model.enums.EmailStatus.FAILED AND e.retryCount < e.maxRetries")
    List<EmailNotificationLog> findRetryableFailedEmails();

    
     // Find all pending emails.
    List<EmailNotificationLog> findByEmailStatusOrderByCreatedAtAsc(EmailStatus emailStatus);

    
     //Find emails for a related entity.
    List<EmailNotificationLog> findByRelatedEntityRef(String relatedEntityRef);

    //Find emails for a related entity of a specific type. 
    List<EmailNotificationLog> findByRelatedEntityRefAndNotificationType(String relatedEntityRef, NotificationType notificationType);

    // Find emails sent within a time period. 
    List<EmailNotificationLog> findByCreatedAtBetween(LocalDateTime startDate, LocalDateTime endDate);

    // Find emails sent to a recipient within a specific type and time period.
     
    @Query("SELECT e FROM EmailNotificationLog e WHERE e.recipientEmail = :email AND e.notificationType = :type AND e.createdAt >= :since ORDER BY e.createdAt DESC")
    List<EmailNotificationLog> findRecentNotificationsForRecipient(
            @Param("email") String email,
            @Param("type") NotificationType type,
            @Param("since") LocalDateTime since
    );

    // Paginated search for emails. 
    Page<EmailNotificationLog> findByEmailStatus(EmailStatus emailStatus, Pageable pageable);

    // Paginated search by recipient and status.
     
    Page<EmailNotificationLog> findByRecipientEmailAndEmailStatus(String recipientEmail, EmailStatus emailStatus, Pageable pageable);

    
    long countByEmailStatus(EmailStatus emailStatus);

    
    long countByNotificationType(NotificationType notificationType);

    
     //Check if a duplicate email notification exists (for deduplication).
     // Returns true if an email of the same type was sent to the same recipient within the specified minutes.
     
    @Query("SELECT CASE WHEN COUNT(e) > 0 THEN true ELSE false END " +
           "FROM EmailNotificationLog e " +
           "WHERE e.recipientEmail = :email " +
           "AND e.notificationType = :type " +
           "AND e.emailStatus = talenttrack.shared.model.enums.EmailStatus.SENT " +
           "AND e.sentAt >= :since")
    boolean existsRecentNotification(
            @Param("email") String email,
            @Param("type") NotificationType type,
            @Param("since") LocalDateTime since
    );
}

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


 
@Repository
public interface EmailNotificationLogRepository extends JpaRepository<EmailNotificationLog, Long> {

    
    List<EmailNotificationLog> findByRecipientEmail(String recipientEmail);

    
    List<EmailNotificationLog> findByNotificationType(NotificationType notificationType);

   
    List<EmailNotificationLog> findByEmailStatus(EmailStatus emailStatus);

     
    @Query("SELECT e FROM EmailNotificationLog e WHERE e.emailStatus = talenttrack.shared.model.enums.EmailStatus.FAILED AND e.retryCount < e.maxRetries")
    List<EmailNotificationLog> findRetryableFailedEmails();

   
    List<EmailNotificationLog> findByEmailStatusOrderByCreatedAtAsc(EmailStatus emailStatus);

    
  
    List<EmailNotificationLog> findByRelatedEntityRef(String relatedEntityRef);

    
    List<EmailNotificationLog> findByRelatedEntityRefAndNotificationType(String relatedEntityRef, NotificationType notificationType);
    List<EmailNotificationLog> findByCreatedAtBetween(LocalDateTime startDate, LocalDateTime endDate);

    
     
    @Query("SELECT e FROM EmailNotificationLog e WHERE e.recipientEmail = :email AND e.notificationType = :type AND e.createdAt >= :since ORDER BY e.createdAt DESC")
    List<EmailNotificationLog> findRecentNotificationsForRecipient(
            @Param("email") String email,
            @Param("type") NotificationType type,
            @Param("since") LocalDateTime since
    );


    Page<EmailNotificationLog> findByEmailStatus(EmailStatus emailStatus, Pageable pageable);

    
     
    Page<EmailNotificationLog> findByRecipientEmailAndEmailStatus(String recipientEmail, EmailStatus emailStatus, Pageable pageable);

    
    long countByEmailStatus(EmailStatus emailStatus);

    
    long countByNotificationType(NotificationType notificationType);

     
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

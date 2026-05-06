package talenttrack.shared.model;

import java.time.LocalDateTime;

import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import talenttrack.shared.model.enums.EmailStatus;
import talenttrack.shared.model.enums.NotificationType;


@Entity
@Table(name = "email_notification_logs",
       indexes = {
           @Index(name = "idx_recipient_email", columnList = "recipientEmail"),
           @Index(name = "idx_notification_type", columnList = "notificationType"),
           @Index(name = "idx_email_status", columnList = "emailStatus"),
           @Index(name = "idx_created_at", columnList = "createdAt")
       })
@EntityListeners(AuditingEntityListener.class)
@Getter @Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EmailNotificationLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private NotificationType notificationType;

    @Column(nullable = false)
    private String recipientEmail;

    @Column(nullable = false)
    private String recipientName;

    @Column(nullable = false)
    private String emailSubject;

    @Column(columnDefinition = "LONGTEXT")
    private String emailContent;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private EmailStatus emailStatus = EmailStatus.PENDING;

    
    
    @Column
    private String relatedEntityRef;

   
    @Column(columnDefinition = "TEXT")
    private String errorMessage;

    
    @Builder.Default
    private Integer retryCount = 0;


    @Builder.Default
    private Integer maxRetries = 3;

     
    @Column
    private LocalDateTime sentAt;

     
    @Column
    private LocalDateTime lastRetryAt;


    @CreatedDate
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

 
    
    public boolean canRetry() {
        return emailStatus == EmailStatus.FAILED && retryCount < maxRetries;
    }


    
    public void recordRetryAttempt() {
        this.retryCount++;
        this.lastRetryAt = LocalDateTime.now();
    }

    
    public void markAsSent() {
        this.emailStatus = EmailStatus.SENT;
        this.sentAt = LocalDateTime.now();
        this.errorMessage = null;
    }
    
     
    public void markAsFailed(String errorMsg) {
        this.emailStatus = EmailStatus.FAILED;
        this.errorMessage = errorMsg;
    }
}

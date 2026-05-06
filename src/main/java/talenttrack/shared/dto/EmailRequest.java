package talenttrack.shared.dto;

import java.util.HashMap;
import java.util.Map;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.NonNull;
import lombok.Setter;
import talenttrack.shared.model.enums.NotificationType;


 
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EmailRequest {

    
    @NonNull
    private String recipientEmail;

    private String recipientName;

    @NonNull
    private String subject;

    private String body;

     
    private String templateName;
      
    @Builder.Default
    private Map<String, Object> templateVariables = new HashMap<>();

    private NotificationType notificationType;

    private String relatedEntityRef;

    @Builder.Default
    private boolean async = true;


    @Builder.Default
    private int priority = 5;

    public EmailRequest addVariable(String key, Object value) {
        this.templateVariables.put(key, value);
        return this;
    }

    public EmailRequest addVariables(Map<String, Object> variables) {
        this.templateVariables.putAll(variables);
        return this;
    }
}

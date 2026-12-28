package eu.cqse.qcs.jiratasks.jiraclient;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * The currently authenticated Jira user, as returned by
 * {@code /rest/api/2/myself}.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class JiraUser {

    /** User name (Jira Server/Data Center only, not set in Jira Cloud) */
    @JsonProperty("name")
    private String name;

    /** Display name, e.g. "Jane Doe" */
    @JsonProperty("displayName")
    private String displayName;

    /** Email address, may be hidden depending on privacy settings */
    @JsonProperty("emailAddress")
    private String emailAddress;

    public String getName() {
        return name;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getEmailAddress() {
        return emailAddress;
    }

    @Override
    public String toString() {
        StringBuilder builder = new StringBuilder(String.valueOf(displayName));
        if (name != null) {
            builder.append(" (").append(name).append(")");
        } else if (emailAddress != null) {
            builder.append(" (").append(emailAddress).append(")");
        }
        return builder.toString();
    }
}



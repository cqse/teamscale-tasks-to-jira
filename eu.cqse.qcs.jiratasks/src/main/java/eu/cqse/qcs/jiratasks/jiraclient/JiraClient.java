package eu.cqse.qcs.jiratasks.jiraclient;

import java.io.IOException;
import java.util.HashMap;

import eu.cqse.qcs.jiratasks.JiraTaskCreatorUtils;
import eu.cqse.qcs.jiratasks.JiraTaskException;
import eu.cqse.qcs.jiratasks.RestClientBase;
import eu.cqse.qcs.jiratasks.TasksToJiraSettings;
import eu.cqse.qcs.jiratasks.teamscaleclient.Task;
import org.conqat.lib.commons.string.StringUtils;
import retrofit2.Response;

/**
 * Client for Jira REST API
 */
public class JiraClient extends RestClientBase {

	/** Service API */
	private final IJiraAPI jiraAPI;

	/** Constructor */
	public JiraClient(TasksToJiraSettings settings) {
		super("Jira", settings);
		if (settings.jiraToken != null) {
			// Personal Access Token (Jira Server/Data Center)
			jiraAPI = createAPI(IJiraAPI.class, settings.jiraUrl, "Bearer " + settings.jiraToken,
					settings.jiraTrustAllSslCerts);
		} else {
			jiraAPI = createAPI(IJiraAPI.class, settings.jiraUrl, settings.jiraUser, settings.jiraPassword,
					settings.jiraTrustAllSslCerts);
		}
	}

    /**
     * Verifies that the configured credentials are accepted by Jira by fetching
     * the current user. Does not change anything in Jira.
     *
     * @return the authenticated user
     * @throws JiraTaskException if Jira is unreachable or rejects the credentials
     */
    public JiraUser verifyAuthentication() throws JiraTaskException {
        Response<JiraUser> response;
        try {
            response = jiraAPI.getCurrentUser().execute();
        } catch (IOException e) {
            throw new JiraTaskException("Could not connect to Jira at " + settings.jiraUrl, e);
        }

        if (response.code() == 401 || response.code() == 403) {
            String method = settings.jiraToken != null ? "token (jiraToken)" : "user/password (jiraUser/jiraPassword)";
            String reason = response.headers().get("X-Seraph-LoginReason");
            throw new JiraTaskException("Jira rejected the configured " + method + ": HTTP " + response.code()
                    + (reason != null ? ", reason: " + reason : ""), null);
        }
        if (!response.isSuccessful() || response.body() == null) {
            throw new JiraTaskException("Unexpected response from Jira when verifying authentication: HTTP "
                    + response.code() + " (is jiraUrl correct?)", null);
        }
        return response.body();
    }

    /**
	 * Pushes a {@link Task} as new issue to Jira
	 *
	 * @return the {@link IssueResponse} for the created issue
	 */
	public IssueResponse pushTask(Task task) throws JiraTaskException {
		try {
			IssueResponse newIssue = createNewIssue(task);
			addLinkToTask(task, newIssue.getId());
			return newIssue;
		} catch (IOException e) {
			throw new JiraTaskException("Error when trying to push task " + task.getId() + " to Jira", e);
		}
	}

	/**
	 * Adds a remote link pointing the task in Teamscale to the Jira issue of the
	 * given id.
	 */
	private void addLinkToTask(Task task, String issueId) throws IOException {
		RemoteLink remoteLink = new RemoteLink(JiraTaskCreatorUtils.buildUrlForTask(settings, task),
				"Teamscale: Task#" + task.getId(), settings.teamscaleUrl + "/favicon.ico");
		Response<Void> response = jiraAPI.createRemoteLink(issueId, remoteLink).execute();
		throwErrorOnUnsuccessfulResponse(response);
	}

	/**
	 * Creates a new Jira issue from the given {@link Task}
	 */
	private IssueResponse createNewIssue(Task task) throws IOException {
		Issue issue = new Issue(settings.jiraProject, buildIssueTitle(task), buildIssueDescription(task),
				settings.jiraIssueType);
		if (!StringUtils.isEmpty(settings.jiraEpicLinkFieldName) && !StringUtils.isEmpty(settings.jiraEpicKey)) {
			if(settings.jiraEpicLinkFieldName.equals("parent")){
				var value = new HashMap<String, String>();
				value.put("key", settings.jiraEpicKey);
				issue.setAdditionalField(settings.jiraEpicLinkFieldName, value);
			} else {
				issue.setAdditionalField(settings.jiraEpicLinkFieldName, settings.jiraEpicKey);
			}
		}
		issue.setAdditionalFields(settings.jiraAdditionalFields);
		Response<IssueResponse> response = jiraAPI.createIssue(issue).execute();
		throwErrorOnUnsuccessfulResponse(response);
		return response.body();
	}

	/**
	 * Builds the title for the issue by prepending a prefix, if set.
	 */
	private String buildIssueTitle(Task task) {
		String titlePrefix = settings.issueTitlePrefix;

		if (titlePrefix == null || titlePrefix.isEmpty()) {
			return task.getSubject();
		}

		return titlePrefix + " " + task.getSubject();
	}

	/**
	 * Builds the description Text for the issue
	 */
	private String buildIssueDescription(Task task) {
		String taskLink = "[Task #" + task.getId() + "|" + JiraTaskCreatorUtils.buildUrlForTask(settings, task) + "]";

		return JiraTaskCreatorUtils.convertMarkdownToJira(task.getDescription()) + "\n\n"
				+ settings.taskLinkText.replace("{task}", taskLink);

	}

}

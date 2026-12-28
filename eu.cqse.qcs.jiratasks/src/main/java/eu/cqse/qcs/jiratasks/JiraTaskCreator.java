package eu.cqse.qcs.jiratasks;

import eu.cqse.qcs.jiratasks.jiraclient.IssueResponse;
import eu.cqse.qcs.jiratasks.jiraclient.JiraClient;
import eu.cqse.qcs.jiratasks.jiraclient.JiraUser;
import eu.cqse.qcs.jiratasks.teamscaleclient.Task;
import eu.cqse.qcs.jiratasks.teamscaleclient.TeamscaleClient;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Creator for Jira issues from Teamscale tasks.
 */
public class JiraTaskCreator {

	/** basic settings, e.g. server urls */
	private final TasksToJiraSettings settings;
	/** Client to access Teamscale */
	private final TeamscaleClient teamscaleClient;
	/** Client to access Jira */
	private final JiraClient jiraClient;

	/**
	 * Main method - requires path to settings file as first argument and ids of
	 * tasks to create in Jira as following arguments.
	 */
	public static void main(String[] args) {
		if (args.length < 2) {
			System.err.println("Error: Expected argument for settings file and at least one task id");
		}
		try {
			TasksToJiraSettings settings = new TasksToJiraSettings(new File(args[0]));
			List<Integer> taskIds = new ArrayList<>();
			for (int i = 1; i < args.length; i++) {
				taskIds.add(Integer.parseInt(args[i]));
			}
			JiraTaskCreator taskCreator = new JiraTaskCreator(settings);
			taskCreator.run(taskIds);
		} catch (Exception e) {
			e.printStackTrace();
			System.exit(1);
		}
		System.exit(0);
	}

	JiraTaskCreator(TasksToJiraSettings settings) {
		this.settings = settings;
		teamscaleClient = new TeamscaleClient(settings);
		jiraClient = new JiraClient(settings);
	}

	/**
	 * Runs task creation.
	 */
	 void run(List<Integer> taskIds) throws JiraTaskException {
		 JiraUser jiraUser = jiraClient.verifyAuthentication();
         System.out.println("Authenticated at Jira as " + jiraUser);

         List<Task> selectedTasks = readTasksFromTeamscale(taskIds);
		 for (Integer taskId : taskIds) {
			 if (selectedTasks.stream().noneMatch(task -> task.getId() == taskId)) {
				 System.err.println("Warning: Task " + taskId + " not found in Teamscale project " + settings.teamscaleProject);
			 }
		 }

		 for (Task task : selectedTasks) {
			 System.out.println("\n" + task.getId() + " : " + task.getSubject());
			 IssueResponse newIssue = pushTaskToJira(task);
			 updateTaskInTeamscale(task, newIssue);
		 }
		 System.out.println("\nfinished.");
	}

	/**
	 * Reads task objects from Teamscale
	 */
	private List<Task> readTasksFromTeamscale(List<Integer> taskIds) throws JiraTaskException {
        return teamscaleClient.retrieveTasks(taskIds);
	}

	/**
	 * Pushes a task to Jira
	 */
	private IssueResponse pushTaskToJira(Task task) throws JiraTaskException {
		IssueResponse newIssue = jiraClient.pushTask(task);
		System.out.println("  pushed to Jira, issue: " + newIssue.getKey());
		return newIssue;
	}

	/**
	 * Updates the task in Teamscale to add information on the Jira issue.
	 */
	private void updateTaskInTeamscale(Task task, IssueResponse newIssue) throws JiraTaskException {
		addIssueLinkToTask(task, newIssue);
		teamscaleClient.updateTask(task);
		System.out.println("  added Jira link in task");
	}

	/**
	 * Adds an link to the Jira issue to the task description.
	 */
	private void addIssueLinkToTask(Task task, IssueResponse issue) {
		String markdownIssueLink = "\n\n*Jira Issue: [" + issue.getKey() + "](" + settings.jiraUrl + "/browse/"
				+ issue.getKey() + ")*";
		task.setDescription(task.getDescription() + markdownIssueLink);
	}

}

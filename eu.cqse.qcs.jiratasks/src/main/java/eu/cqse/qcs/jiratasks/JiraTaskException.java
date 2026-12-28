package eu.cqse.qcs.jiratasks;

import java.io.Serial;

/**
 * Exceptions of {@link JiraTaskCreator} 
 */
public class JiraTaskException extends Exception {

	@Serial
    private static final long serialVersionUID = 1L;

	public JiraTaskException(String message, Exception e) {
		super(message, e);
	}

}

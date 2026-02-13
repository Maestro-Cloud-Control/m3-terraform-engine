package team.syndicate.terraform.engine.management.exception;

public class ManagementException extends RuntimeException {

    public ManagementException() {
        super();
    }

    public ManagementException(String message) {
        super(message);
    }

    public ManagementException(String message, Throwable cause) {
        super(message, cause);
    }
}

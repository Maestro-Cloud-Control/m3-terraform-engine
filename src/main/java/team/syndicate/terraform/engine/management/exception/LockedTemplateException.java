package team.syndicate.terraform.engine.management.exception;

public class LockedTemplateException extends RuntimeException {

    public LockedTemplateException(String message) {
        super(message);
    }
}

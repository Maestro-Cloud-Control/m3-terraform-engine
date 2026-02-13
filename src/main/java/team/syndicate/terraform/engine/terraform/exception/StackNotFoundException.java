package team.syndicate.terraform.engine.terraform.exception;

public class StackNotFoundException extends RuntimeException {

    public StackNotFoundException(String message) {
        super(message);
    }
}

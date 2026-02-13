package team.syndicate.terraform.engine.management.exception;

public class ConcurrentActionException extends RuntimeException {

    public ConcurrentActionException(String message) {
        super(message);
    }
}

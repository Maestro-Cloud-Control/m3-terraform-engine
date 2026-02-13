package team.syndicate.terraform.engine.terraform.exception;

public class TerraformExecutionException extends RuntimeException {

    public TerraformExecutionException(String message) {
        super(message);
    }

    public TerraformExecutionException(String message, Throwable cause) {
        super(message, cause);
    }
}

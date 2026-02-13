package team.syndicate.terraform.engine.terraform.exception;

import team.syndicate.terraform.engine.terraform.command.IConsoleCommand;

import java.util.Optional;

public class PipelineCommandFailureException extends PipeLineInterruptionException {

    private static final String ERROR_MESSAGE_PATTERN = "Console command %s failed with exit code %d";

    private final String command;
    private final String error;
    private final int errorCode;

    public PipelineCommandFailureException(IConsoleCommand command, String error, int errorCode) {
        super(String.format(ERROR_MESSAGE_PATTERN, command, errorCode));
        this.command = Optional.ofNullable(command).map(IConsoleCommand::toString).orElse(null);
        this.error = error;
        this.errorCode = errorCode;
    }

    public String getCommand() {
        return command;
    }

    public String getError() {
        return error;
    }

    public int getErrorCode() {
        return errorCode;
    }
}

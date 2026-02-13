package team.syndicate.terraform.engine.terraform.command;

import java.nio.file.Path;

public class ConsoleCommandResult {

    private final IConsoleCommand command;
    private final Path outputFilePath;
    private final Path errorFilePath;
    private final int exitCode;

    public ConsoleCommandResult(IConsoleCommand command, Path outputFilePath, Path errorFilePath, int exitCode) {
        this.command = command;
        this.outputFilePath = outputFilePath;
        this.errorFilePath = errorFilePath;
        this.exitCode = exitCode;
    }

    public IConsoleCommand getCommand() {
        return command;
    }

    public Path getOutputFilePath() {
        return outputFilePath;
    }

    public Path getErrorFilePath() {
        return errorFilePath;
    }

    public int getExitCode() {
        return exitCode;
    }

    public boolean isSuccessful() {
        return exitCode == 0;
    }

    @Override
    public String toString() {
        return "ConsoleCommandResult{" +
                "command=" + command +
                ", exitCode=" + exitCode +
                '}';
    }
}

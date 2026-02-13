package team.syndicate.terraform.engine.terraform.executor.pipeline;

import team.syndicate.terraform.engine.terraform.command.ConsoleCommandResult;
import team.syndicate.terraform.engine.terraform.exception.PipeLineInterruptionException;
import team.syndicate.terraform.engine.terraform.exception.PipelineCommandFailureException;
import team.syndicate.terraform.engine.utils.FileUtils;

public enum PipelineContinuationStrategy {

    FAIL_ON_ERROR {
        @Override
        public void applyStrategy(final ConsoleCommandResult commandResult) {
            if (!commandResult.isSuccessful()) {
                final String errorMessage = FileUtils.extractFirstError(commandResult.getErrorFilePath());
                throw new PipelineCommandFailureException(
                        commandResult.getCommand(), errorMessage, commandResult.getExitCode());
            }
        }

        @Override
        public void applyStrategy(final Exception e) {
            throw new PipeLineInterruptionException(
                    String.format("An error occurred during pipeline execution: %s", e.getMessage()));
        }
    },
    PROCEED {
        @Override
        public void applyStrategy(final ConsoleCommandResult commandResult) {
            // do nothing
        }

        @Override
        public void applyStrategy(final Exception e) {
            // do nothing
        }
    };

    public abstract void applyStrategy(final ConsoleCommandResult commandResult);

    public abstract void applyStrategy(final Exception e);
}

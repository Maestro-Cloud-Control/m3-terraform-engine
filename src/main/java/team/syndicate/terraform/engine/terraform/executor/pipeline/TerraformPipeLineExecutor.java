package team.syndicate.terraform.engine.terraform.executor.pipeline;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import team.syndicate.terraform.engine.terraform.command.ConsoleCommandResult;
import team.syndicate.terraform.engine.terraform.command.IConsoleCommand;
import team.syndicate.terraform.engine.terraform.exception.PipeLineInterruptionException;
import team.syndicate.terraform.engine.terraform.integration.TerraformPipeLineContext;

import java.io.File;
import java.nio.file.Path;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class TerraformPipeLineExecutor {

    private static final Logger LOG = LoggerFactory.getLogger(TerraformPipeLineExecutor.class);

    private static final String OUTPUT_PATH_PATTERN = "terraform-output-%s.log";
    private static final String ERROR_PATH_PATTERN = "terraform-error-%s.log";

    private TerraformPipeLineExecutor() {
        throw new UnsupportedOperationException("Class is not designed for an instantiation");
    }

    public static void executePipeline(TerraformPipeLine pipeLine, boolean acceptOptional,
                                       Map<IConsoleCommand, ConsoleCommandResult> results) {
        final File executionDirectory = pipeLine.getWorkingDirectory();
        final TerraformPipeLineContext context = pipeLine.getContext();
        final Collection<TerraformPipeLineCommand> commands = pipeLine.getCommands();

        for (TerraformPipeLineCommand pipeLineCommand : commands) {
            IConsoleCommand command = pipeLineCommand.getConsoleCommand();
            LOG.info("Executing pipeline command: {}", command);

            try {
                beforeExecution(context, pipeLineCommand);
                List<String> commandTokens = command.getCommandTokens(acceptOptional);
                Path outputFilePath = executionDirectory.toPath().resolve(String.format(OUTPUT_PATH_PATTERN, command.getName()));
                Path errorFilePath = executionDirectory.toPath().resolve(String.format(ERROR_PATH_PATTERN, command.getName()));
                ProcessBuilder processBuilder = new ProcessBuilder(commandTokens.toArray(String[]::new)).directory(executionDirectory)
                        .redirectOutput(outputFilePath.toFile())
                        .redirectError(errorFilePath.toFile());
                Process process = processBuilder.start();
                int exitCode = process.waitFor();
                ConsoleCommandResult result = new ConsoleCommandResult(command, outputFilePath, errorFilePath, exitCode);
                results.put(pipeLineCommand.getConsoleCommand(), result);
                afterExecution(context, pipeLineCommand, result);
                applyContinuationStrategy(pipeLineCommand, result, pipeLine.getContinuationStrategy());
            } catch (PipeLineInterruptionException e) {
                throw e;
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                handleException(e, pipeLineCommand, pipeLine.getContinuationStrategy());
            } catch (Exception e) {
                LOG.error("An error occurred during {} command execution: {}",
                        pipeLineCommand.getConsoleCommand(), e.getMessage(), e);
                handleException(e, pipeLineCommand, pipeLine.getContinuationStrategy());
            }
        }
    }

    private static void handleException(final Exception e, final TerraformPipeLineCommand pipeLineCommand,
                                        final PipelineContinuationStrategy pipelineContinuationStrategy) {
        LOG.error("An error occurred during {} command execution: {}", pipeLineCommand.getConsoleCommand(), e.getMessage(), e);
        applyContinuationStrategy(pipeLineCommand, e, pipelineContinuationStrategy);
    }

    private static void beforeExecution(TerraformPipeLineContext context, TerraformPipeLineCommand pipeLineCommand) {
        Optional.ofNullable(pipeLineCommand.getPreProcessor())
                .ifPresent(preProcessor -> preProcessor.apply(context));
    }

    private static void afterExecution(TerraformPipeLineContext context,
                                       TerraformPipeLineCommand pipeLineCommand,
                                       ConsoleCommandResult commandResult) {
        Optional.ofNullable(pipeLineCommand.getPostProcessor())
                .ifPresent(postProcessor -> postProcessor.apply(context, commandResult));
    }

    private static void applyContinuationStrategy(final TerraformPipeLineCommand pipeLineCommand,
                                                  final ConsoleCommandResult result,
                                                  final PipelineContinuationStrategy pipelineContinuationStrategy) {
        final PipelineContinuationStrategy strategy = Optional.ofNullable(pipeLineCommand.getContinuationStrategy())
                .orElse(pipelineContinuationStrategy);
        strategy.applyStrategy(result);
    }

    private static void applyContinuationStrategy(final TerraformPipeLineCommand pipeLineCommand,
                                                  final Exception e,
                                                  final PipelineContinuationStrategy pipelineContinuationStrategy) {
        final PipelineContinuationStrategy strategy = Optional.ofNullable(pipeLineCommand.getContinuationStrategy())
                .orElse(pipelineContinuationStrategy);
        strategy.applyStrategy(e);
    }
}

package team.syndicate.terraform.engine.terraform.executor.pipeline;

import team.syndicate.terraform.engine.terraform.command.ConsoleCommandResult;
import team.syndicate.terraform.engine.terraform.command.IConsoleCommand;
import team.syndicate.terraform.engine.terraform.integration.TerraformPipeLineContext;

import java.util.function.BiFunction;
import java.util.function.Function;

public class TerraformPipeLineCommand {

    private final IConsoleCommand consoleCommand;

    private final Function<TerraformPipeLineContext, Void> preProcessor;
    private final BiFunction<TerraformPipeLineContext, ConsoleCommandResult, Void> postProcessor;
    private final PipelineContinuationStrategy continuationStrategy;

    public TerraformPipeLineCommand(IConsoleCommand consoleCommand) {
        this(consoleCommand, null, null, null);
    }

    public TerraformPipeLineCommand(IConsoleCommand consoleCommand,
                                    BiFunction<TerraformPipeLineContext, ConsoleCommandResult, Void> postProcessor) {
        this(consoleCommand, null, postProcessor, null);
    }

    public TerraformPipeLineCommand(IConsoleCommand consoleCommand,
                                    Function<TerraformPipeLineContext, Void> preProcessor,
                                    BiFunction<TerraformPipeLineContext, ConsoleCommandResult, Void> postProcessor) {
        this(consoleCommand, preProcessor, postProcessor, null);
    }

    public TerraformPipeLineCommand(IConsoleCommand consoleCommand,
                                    Function<TerraformPipeLineContext, Void> preProcessor,
                                    BiFunction<TerraformPipeLineContext, ConsoleCommandResult, Void> postProcessor,
                                    PipelineContinuationStrategy continuationStrategy) {
        this.consoleCommand = consoleCommand;
        this.preProcessor = preProcessor;
        this.postProcessor = postProcessor;
        this.continuationStrategy = continuationStrategy;
    }

    public IConsoleCommand getConsoleCommand() {
        return consoleCommand;
    }

    public Function<TerraformPipeLineContext, Void> getPreProcessor() {
        return preProcessor;
    }

    public BiFunction<TerraformPipeLineContext, ConsoleCommandResult, Void> getPostProcessor() {
        return postProcessor;
    }

    public PipelineContinuationStrategy getContinuationStrategy() {
        return continuationStrategy;
    }
}

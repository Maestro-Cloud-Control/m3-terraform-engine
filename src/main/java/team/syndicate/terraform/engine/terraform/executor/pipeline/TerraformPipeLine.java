package team.syndicate.terraform.engine.terraform.executor.pipeline;

import team.syndicate.terraform.engine.terraform.integration.TerraformPipeLineContext;

import java.io.File;
import java.util.Collection;

public class TerraformPipeLine {

    private final File workingDirectory;
    private final TerraformPipeLineContext context;
    private final Collection<TerraformPipeLineCommand> commands;
    private final PipelineContinuationStrategy continuationStrategy;

    public TerraformPipeLine(File workingDirectory,
                             TerraformPipeLineContext context,
                             Collection<TerraformPipeLineCommand> commands,
                             PipelineContinuationStrategy continuationStrategy) {
        this.workingDirectory = workingDirectory;
        this.context = context;
        this.commands = commands;
        this.continuationStrategy = continuationStrategy;
    }

    public TerraformPipeLine(File workingDirectory, TerraformPipeLineContext context, Collection<TerraformPipeLineCommand> commands) {
        this(workingDirectory, context, commands, PipelineContinuationStrategy.FAIL_ON_ERROR);
    }

    public File getWorkingDirectory() {
        return workingDirectory;
    }

    public TerraformPipeLineContext getContext() {
        return context;
    }

    public Collection<TerraformPipeLineCommand> getCommands() {
        return commands;
    }

    public PipelineContinuationStrategy getContinuationStrategy() {
        return continuationStrategy;
    }
}

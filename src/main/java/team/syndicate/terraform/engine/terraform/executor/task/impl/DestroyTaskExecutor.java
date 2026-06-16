package team.syndicate.terraform.engine.terraform.executor.task.impl;

import team.syndicate.terraform.engine.terraform.command.ConsoleCommandResult;
import team.syndicate.terraform.engine.terraform.command.IConsoleCommand;
import team.syndicate.terraform.engine.terraform.command.TerraformCommand;
import team.syndicate.terraform.engine.terraform.executor.pipeline.TerraformPipeLine;
import team.syndicate.terraform.engine.terraform.executor.pipeline.TerraformPipeLineCommand;
import team.syndicate.terraform.engine.terraform.executor.task.provider.TerraformTaskExecutorProviderConfiguration;
import team.syndicate.terraform.engine.terraform.integration.IContextExtension;
import team.syndicate.terraform.engine.terraform.integration.TerraformPipeLineContext;
import team.syndicate.terraform.engine.terraform.integration.model.ITerraformStackInfo;
import team.syndicate.terraform.engine.terraform.integration.model.ITerraformTemplateInfo;
import team.syndicate.terraform.engine.terraform.integration.model.TemplateStatus;
import team.syndicate.terraform.engine.terraform.integration.model.TerraformUserVariable;
import team.syndicate.terraform.engine.terraform.integration.task.ExecuteTerraformTaskRequest;
import team.syndicate.terraform.engine.terraform.util.Utils;

import java.io.File;
import java.util.Arrays;
import java.util.Collections;
import java.util.Map;
import java.util.Set;

public class DestroyTaskExecutor extends AbstractTerraformStackTaskExecutor {

    public DestroyTaskExecutor(TerraformTaskExecutorProviderConfiguration configuration) {
        super(configuration);
    }

    @Override
    protected TerraformPipeLineContext gatherContext(final String tenantName, final String templateName,
                                                     final String stackId, final IContextExtension contextExtension) {
        final ITerraformTemplateInfo terraformTemplate = getTerraformTemplate(tenantName, templateName, contextExtension);
        final ITerraformStackInfo stack = getStack(stackId);
        return new TerraformPipeLineContext(tenantName, terraformTemplate, stack, contextExtension);
    }

    @Override
    protected Map<String, TerraformUserVariable> gatherVariables(final TerraformPipeLineContext context,
                                                                 final ExecuteTerraformTaskRequest task) {
        final ITerraformStackInfo stack = context.getStack();
        final Map<String, TerraformUserVariable> stackVariables = stack.getVariables();
        if (Utils.isEmpty(stackVariables)) {
            return Collections.emptyMap();
        }

        return Map.copyOf(stackVariables);
    }

    @Override
    protected void beforePipeLine(final TerraformPipeLineContext context) {
        updateStatus(context, TemplateStatus.STACK_DESTROYING);
    }

    @Override
    protected Set<String> getFilesForExecution(final TerraformPipeLineContext context) {
        return Set.of(Utils.LOCK_FILE, Utils.STATE_FILE, context.getTemplate().getTemplateFileName());
    }

    @Override
    protected TerraformPipeLine getExecutionPipeLine(final File executionDirectory,
                                                     final TerraformPipeLineContext context) {
        final TerraformPipeLineCommand init = new TerraformPipeLineCommand(TerraformCommand.INIT);
        final TerraformPipeLineCommand planDestroy = new TerraformPipeLineCommand(TerraformCommand.PLAN_DESTROY, super::saveExecutionLogs);
        final TerraformPipeLineCommand destroy = new TerraformPipeLineCommand(TerraformCommand.DESTROY, super::saveExecutionLogs);
        return new TerraformPipeLine(executionDirectory, context, Arrays.asList(init, planDestroy, destroy));
    }

    @Override
    protected void handlePipeLineFailure(final TerraformPipeLineContext context,
                                         final Map<IConsoleCommand, ConsoleCommandResult> pipeLineResults,
                                         final String failureMessage) {
        updateStatusAndInfrastructureModification(context, TemplateStatus.FAILED_TO_DESTROY, failureMessage);
    }

    @Override
    protected void handlePipeLineSuccess(final TerraformPipeLineContext context,
                                         final Map<IConsoleCommand, ConsoleCommandResult> pipeLineResults) {
        updateStatus(context, TemplateStatus.DESTROYED);
        fileManager.clearStackDirectory(context);
        stackInfoManager.deleteStack(context.getStack());
        sensitiveVariableManager.deleteStackSecrets(context.getTemplate(), context.getStack());
        populateWithStackInfo(context.getTemplate(), null);
    }

    @Override
    protected void handlePipeLineError(final Exception e, final TerraformPipeLineContext context,
                                       final Map<IConsoleCommand, ConsoleCommandResult> pipeLineResults) {
        saveExecutionLogsIfInitFailed(context, pipeLineResults);
        updateStatusAndInfrastructureModification(context, TemplateStatus.FAILED_TO_DESTROY, Utils.extractErrorMessage(e));
    }

    @Override
    protected Set<String> getFilesForSync(TerraformPipeLineContext context) {
        return Collections.emptySet();
    }
}

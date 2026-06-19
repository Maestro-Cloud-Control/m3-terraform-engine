package team.syndicate.terraform.engine.terraform.executor.task.impl;

import team.syndicate.terraform.engine.terraform.command.ConsoleCommandResult;
import team.syndicate.terraform.engine.terraform.command.IConsoleCommand;
import team.syndicate.terraform.engine.terraform.command.TerraformCommand;
import team.syndicate.terraform.engine.terraform.executor.pipeline.TerraformPipeLine;
import team.syndicate.terraform.engine.terraform.executor.pipeline.TerraformPipeLineCommand;
import team.syndicate.terraform.engine.terraform.executor.task.provider.TerraformTaskExecutorProviderConfiguration;
import team.syndicate.terraform.engine.terraform.integration.TerraformPipeLineContext;
import team.syndicate.terraform.engine.terraform.integration.model.ITerraformTemplateInfo;
import team.syndicate.terraform.engine.terraform.integration.model.TemplateStatus;
import team.syndicate.terraform.engine.terraform.integration.model.TerraformUserVariable;
import team.syndicate.terraform.engine.terraform.integration.task.ExecuteTerraformTaskRequest;
import team.syndicate.terraform.engine.terraform.util.Utils;

import java.io.File;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public class PlanTaskExecutor extends AbstractTerraformTaskExecutor {

    public PlanTaskExecutor(TerraformTaskExecutorProviderConfiguration configuration) {
        super(configuration);
    }

    @Override
    protected Map<String, TerraformUserVariable> gatherVariables(final TerraformPipeLineContext context,
                                                                 final ExecuteTerraformTaskRequest task) {
        final Map<String, TerraformUserVariable> requestVariables = task.getVariables();
        final ITerraformTemplateInfo template = context.getTemplate();
        final Map<String, TerraformUserVariable> predefinedTemplateVariables = template.getUserVariables();
        final Map<String, TerraformUserVariable> resultVariables;
        if (Utils.isEmpty(predefinedTemplateVariables)) {
            if (Utils.isEmpty(requestVariables)) {
                resultVariables = new HashMap<>();
            } else {
                resultVariables = new HashMap<>(requestVariables);
            }
        } else {
            resultVariables = new HashMap<>(predefinedTemplateVariables);
            resultVariables.putAll(requestVariables);
        }

        fillVariables(template, resultVariables, task);
        return Map.copyOf(resultVariables);
    }

    @Override
    protected void beforePipeLine(final TerraformPipeLineContext context) {
        updateStatus(context, TemplateStatus.PLANNING);
    }

    @Override
    protected Set<String> getFilesForExecution(final TerraformPipeLineContext context) {
        return Collections.singleton(Utils.LOCK_FILE);
    }

    @Override
    protected TerraformPipeLine getExecutionPipeLine(final File executionDirectory, final TerraformPipeLineContext context) {
        final TerraformPipeLineCommand init = new TerraformPipeLineCommand(TerraformCommand.INIT);
        final TerraformPipeLineCommand plan = new TerraformPipeLineCommand(TerraformCommand.PLAN, super::saveExecutionLogs);
        return new TerraformPipeLine(executionDirectory, context, Arrays.asList(init, plan));
    }

    @Override
    protected void handlePipeLineFailure(final TerraformPipeLineContext context,
                                         final Map<IConsoleCommand, ConsoleCommandResult> pipeLineResults,
                                         final String failureMessage) {
        updateStatus(context, TemplateStatus.FAILED_TO_PLAN, failureMessage);
    }

    @Override
    protected void handlePipeLineSuccess(final TerraformPipeLineContext context,
                                         final Map<IConsoleCommand, ConsoleCommandResult> pipeLineResults) {
        updateStatus(context, TemplateStatus.PLANNED);
    }

    @Override
    protected void handlePipeLineError(final Exception e, final TerraformPipeLineContext context,
                                       final Map<IConsoleCommand, ConsoleCommandResult> pipeLineResults) {
        saveExecutionLogsIfInitFailed(context, pipeLineResults);
        updateStatus(context, TemplateStatus.FAILED_TO_PLAN, Utils.extractErrorMessage(e));
    }

    @Override
    protected Set<String> getFilesForSync(TerraformPipeLineContext context) {
        return Set.of(Utils.LOCK_FILE, Utils.PLAN_FILE);
    }
}

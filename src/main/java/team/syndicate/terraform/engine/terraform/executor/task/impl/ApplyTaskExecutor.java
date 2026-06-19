package team.syndicate.terraform.engine.terraform.executor.task.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import team.syndicate.terraform.engine.terraform.command.ConsoleCommandResult;
import team.syndicate.terraform.engine.terraform.command.IConsoleCommand;
import team.syndicate.terraform.engine.terraform.command.TerraformCommand;
import team.syndicate.terraform.engine.terraform.exception.TerraformExecutionException;
import team.syndicate.terraform.engine.terraform.executor.pipeline.PipelineContinuationStrategy;
import team.syndicate.terraform.engine.terraform.executor.pipeline.TerraformPipeLine;
import team.syndicate.terraform.engine.terraform.executor.pipeline.TerraformPipeLineCommand;
import team.syndicate.terraform.engine.terraform.executor.task.provider.TerraformTaskExecutorProviderConfiguration;
import team.syndicate.terraform.engine.terraform.integration.IContextExtension;
import team.syndicate.terraform.engine.terraform.integration.TerraformPipeLineContext;
import team.syndicate.terraform.engine.terraform.integration.model.ITerraformStackInfo;
import team.syndicate.terraform.engine.terraform.integration.model.ITerraformTemplateInfo;
import team.syndicate.terraform.engine.terraform.integration.model.TemplateStatus;
import team.syndicate.terraform.engine.terraform.integration.model.TerraformTemplateVariable;
import team.syndicate.terraform.engine.terraform.integration.model.TerraformUserVariable;
import team.syndicate.terraform.engine.terraform.integration.task.ExecuteTerraformTaskRequest;
import team.syndicate.terraform.engine.terraform.util.JsonUtils;
import team.syndicate.terraform.engine.terraform.util.Utils;
import team.syndicate.terraform.engine.utils.FileUtils;
import team.syndicate.terraform.engine.utils.StringUtils;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.SequenceInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public class ApplyTaskExecutor extends AbstractTerraformStackTaskExecutor {

    private static final byte[] SHOW_COMMAND_ERROR_PREFIX = "Cannot describe terraform resources: ".getBytes(StandardCharsets.UTF_8);

    public ApplyTaskExecutor(TerraformTaskExecutorProviderConfiguration configuration) {
        super(configuration);
    }

    @Override
    protected TerraformPipeLineContext gatherContext(final String tenantName, final String templateName,
                                                     final String stackId, final IContextExtension contextExtension) {
        final ITerraformTemplateInfo terraformTemplate = getTerraformTemplate(tenantName, templateName, contextExtension);
        final ITerraformStackInfo stack;
        boolean stackReuse = false;
        if (terraformTemplate.isMultiStack()) {
            if (StringUtils.isBlank(stackId)) {
                stack = createStack(terraformTemplate, tenantName, contextExtension);
            } else {
                stack = getStack(stackId);
                stackInfoManager.actualizeStackInfo(stack, terraformTemplate, contextExtension);
                stackReuse = true;
            }
        } else {
            Optional<ITerraformStackInfo> templateStack = stackInfoManager.getSingleStack(terraformTemplate);
            if (templateStack.isPresent()) {
                stack = templateStack.get();
                stackInfoManager.actualizeStackInfo(stack, terraformTemplate, contextExtension);
                stackReuse = true;
            } else {
                stack = createStack(terraformTemplate, tenantName, contextExtension);
                populateWithStackInfo(terraformTemplate, stack);
            }
        }
        return new TerraformPipeLineContext(tenantName, terraformTemplate, stack, stackReuse, true, contextExtension);
    }

    private ITerraformStackInfo createStack(final ITerraformTemplateInfo template,
                                            final String tenantName,
                                            final IContextExtension contextExtension) {
        if (template.isSystem()) {
            return stackInfoManager.createStack(template, tenantName, contextExtension);
        }
        return stackInfoManager.createStack(template, template.getTenantName(), contextExtension);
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
        final Map<String, TerraformUserVariable> securedStackVariables = secureStackVariables(context, resultVariables);
        stackInfoManager.updateStackVariables(context.getStack(), securedStackVariables);

        return Map.copyOf(resultVariables);
    }

    private Map<String, TerraformUserVariable> secureStackVariables(final TerraformPipeLineContext context,
                                                                    final Map<String, TerraformUserVariable> stackVariables) {
        if (Utils.isEmpty(stackVariables)) {
            return stackVariables;
        }

        final ITerraformTemplateInfo template = context.getTemplate();
        final Map<String, TerraformTemplateVariable> templateVariables = template.getTemplateVariables();
        final Set<String> sensitiveVariableNames = templateVariables.values().stream()
                .filter(TerraformTemplateVariable::isSensitive)
                .map(TerraformTemplateVariable::getName)
                .collect(Collectors.toSet());
        if (Utils.isEmpty(sensitiveVariableNames) || Collections.disjoint(sensitiveVariableNames, stackVariables.keySet())) {
            return stackVariables;
        }

        final boolean containsPredefinedSecuredVariables = stackVariables.values().stream()
                .anyMatch(TerraformUserVariable::isSecured);
        final Map<String, Object> predefinedSecrets = containsPredefinedSecuredVariables
                ? sensitiveVariableManager.getPredefinedSecrets(template) : Collections.emptyMap();
        final Map<String, TerraformUserVariable> securedStackVariables = HashMap.newHashMap(stackVariables.size());
        final Map<String, Object> stackSecrets = new HashMap<>();
        for (Map.Entry<String, TerraformUserVariable> entry : stackVariables.entrySet()) {
            final String variableName = entry.getKey();
            final TerraformUserVariable variable = entry.getValue();
            if (variable.isSecured()) {
                stackSecrets.put(variableName, predefinedSecrets.get(variableName));
                securedStackVariables.put(variableName, variable);
            } else if (sensitiveVariableNames.contains(variableName)) {
                stackSecrets.put(variableName, variable.getValue());
                variable.secure();
                securedStackVariables.put(variableName, variable);
            } else {
                securedStackVariables.put(variableName, variable);
            }
        }

        sensitiveVariableManager.saveStackSecrets(template, context.getStack(), stackSecrets);
        return securedStackVariables;
    }

    @Override
    protected void beforePipeLine(final TerraformPipeLineContext context) {
        updateStatus(context, TemplateStatus.PLANNING);
    }

    @Override
    protected File downloadTemplateFile(final TerraformPipeLineContext context, final File executionDirectory) {
        final File templateFile = super.downloadTemplateFile(context, executionDirectory);
        copyTemplate(context, executionDirectory);
        copyExecutionFiles(context);
        return templateFile;
    }

    private void copyTemplate(final TerraformPipeLineContext context, final File executionDirectory) {
        try {
            fileManager.uploadTemplateDirectory(context, executionDirectory);
        } catch (Exception e) {
            logger.error(e.getMessage(), e);
            throw new TerraformExecutionException("An error occurred during template copying");
        }
    }

    private void copyExecutionFiles(final TerraformPipeLineContext context) {
        try {
            fileManager.copyExecutionFile(context, Utils.LOCK_FILE);
        } catch (Exception e) {
            logger.error(e.getMessage(), e);
            throw new TerraformExecutionException("An error occurred during execution file copying");
        }
    }

    @Override
    protected Set<String> getFilesForExecution(final TerraformPipeLineContext context) {
        if (context.isStackReuse()) {
            return Set.of(Utils.LOCK_FILE, Utils.STATE_FILE);
        }
        return Collections.singleton(Utils.LOCK_FILE);
    }

    @Override
    protected TerraformPipeLine getExecutionPipeLine(final File executionDirectory, final TerraformPipeLineContext context) {
        final TerraformPipeLineCommand init = new TerraformPipeLineCommand(TerraformCommand.INIT);
        final TerraformPipeLineCommand plan = new TerraformPipeLineCommand(TerraformCommand.PLAN, this::afterPlan);
        final TerraformPipeLineCommand apply = new TerraformPipeLineCommand(TerraformCommand.APPLY, this::beforeApply,
                super::saveExecutionLogs, PipelineContinuationStrategy.PROCEED);
        final TerraformPipeLineCommand output = new TerraformPipeLineCommand(TerraformCommand.OUTPUT, null,
                this::afterOutput, PipelineContinuationStrategy.PROCEED);
        final TerraformPipeLineCommand show = new TerraformPipeLineCommand(TerraformCommand.SHOW, this::saveResourcesInfo);
        return new TerraformPipeLine(executionDirectory, context, Arrays.asList(init, plan, apply, output, show));
    }

    private Void afterPlan(final TerraformPipeLineContext context,
                           final ConsoleCommandResult commandResult) {
        super.updateStatus(context, TemplateStatus.PLANNED);
        super.saveExecutionLogs(context, commandResult);
        return null;
    }

    private Void beforeApply(final TerraformPipeLineContext context) {
        super.updateStatus(context, TemplateStatus.STACK_CREATING);
        return null;
    }

    private Void afterOutput(final TerraformPipeLineContext context,
                             final ConsoleCommandResult commandResult) {
        final Path outputPath = commandResult.getOutputFilePath();
        if (FileUtils.isFileEmpty(outputPath)) {
            return null;
        }

        final Map<String, OutputParameter> outputMap;
        outputMap = JsonUtils.parseJson(outputPath.toFile(), new TypeReference<>() {});

        final Map<String, Object> resultOutput = outputMap.entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, entry -> entry.getValue().getValue()));
        stackInfoManager.updateStackOutput(context.getStack(), resultOutput);
        return null;
    }

    private Void saveResourcesInfo(final TerraformPipeLineContext context,
                                   final ConsoleCommandResult commandResult) {
        final Path outputPath = commandResult.getOutputFilePath();
        final Path errorPath = commandResult.getErrorFilePath();

        try {
            if (anyResourcesShowed(outputPath)) {
                long size = Files.size(outputPath);
                try (InputStream is = Files.newInputStream(outputPath)) {
                    fileManager.saveResourcesInfo(context, is, size);
                }
            } else {
                if (FileUtils.isFileNotEmpty(errorPath)) {
                    final long totalSize = SHOW_COMMAND_ERROR_PREFIX.length + Files.size(errorPath);
                    final List<InputStream> streams = new ArrayList<>();
                    streams.add(new ByteArrayInputStream(SHOW_COMMAND_ERROR_PREFIX));
                    streams.add(Files.newInputStream(errorPath));

                    try (InputStream combinedStream = new SequenceInputStream(Collections.enumeration(streams))) {
                        fileManager.saveResourcesInfo(context, combinedStream, totalSize);
                    }
                } else {
                    fileManager.saveResourcesInfo(context, InputStream.nullInputStream(), 0);
                }
            }
        } catch (IOException e) {
            logger.error("Failed to process Terraform show command output: {}", e.getMessage(), e);
        }
        return null;
    }

    private boolean anyResourcesShowed(final Path outputPath) {
        try {
            if (FileUtils.isFileEmpty(outputPath)) {
                return false;
            }

            // Optimization: If it's significantly larger than the error message,
            // assume it contains resources.
            if (Files.size(outputPath) > 200) {
                return true;
            }

            // It's a small file. Read it to check the content.
            // Files.readString is safe here because we know it's < 200 bytes.
            final String content = Files.readString(outputPath, StandardCharsets.UTF_8).trim();
            return !content.equals("The state file is empty. No resources are represented.");
        } catch (IOException e) {
            logger.error("Failed to read Terraform show command output file: {}", e.getMessage(), e);
            return false;
        }
    }

    @Override
    protected void handlePipeLineFailure(final TerraformPipeLineContext context,
                                         final Map<IConsoleCommand, ConsoleCommandResult> pipeLineResults,
                                         final String failureMessage) {
        final ConsoleCommandResult showCommandResult = pipeLineResults.get(TerraformCommand.SHOW);
        if (showCommandResult == null || !anyResourcesShowed(showCommandResult.getOutputFilePath())) {
            updateStatusAndInfrastructureModification(context, TemplateStatus.FAILED_TO_CREATE, failureMessage);
        } else {
            updateStatusAndInfrastructureModification(context, TemplateStatus.PARTIALLY_CREATED, failureMessage);
        }
    }

    @Override
    protected void handlePipeLineSuccess(final TerraformPipeLineContext context,
                                         final Map<IConsoleCommand, ConsoleCommandResult> pipeLineResults) {
        updateStatusAndInfrastructureModification(context, TemplateStatus.CREATED);
    }

    @Override
    protected void handlePipeLineError(final Exception e, final TerraformPipeLineContext context,
                                       final Map<IConsoleCommand, ConsoleCommandResult> pipeLineResults) {
        final boolean initFailed = saveExecutionLogsIfInitFailed(context, pipeLineResults);
        if (initFailed || !pipeLineResults.containsKey(TerraformCommand.APPLY)) {
            updateStatusAndInfrastructureModification(context, TemplateStatus.FAILED_TO_PLAN, Utils.extractErrorMessage(e));
        } else {
            updateStatusAndInfrastructureModification(context, TemplateStatus.FAILED_TO_CREATE, Utils.extractErrorMessage(e));
        }
    }

    @Override
    protected Set<String> getFilesForSync(TerraformPipeLineContext context) {
        return Set.of(Utils.LOCK_FILE, Utils.PLAN_FILE, Utils.STATE_FILE,
                context.getTemplate().getTemplateFileName());
    }

    private static class OutputParameter {

        private boolean sensitive;
        private Object type;
        private Object value;

        public boolean isSensitive() {
            return sensitive;
        }

        public Object getType() {
            return type;
        }

        public Object getValue() {
            return value;
        }
    }
}

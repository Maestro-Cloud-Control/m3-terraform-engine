package team.syndicate.terraform.engine.terraform.executor.task.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import team.syndicate.terraform.engine.terraform.command.ConsoleCommandResult;
import team.syndicate.terraform.engine.terraform.command.IConsoleCommand;
import team.syndicate.terraform.engine.terraform.command.TerraformCommand;
import team.syndicate.terraform.engine.terraform.exception.TemplateNotFoundException;
import team.syndicate.terraform.engine.terraform.exception.TerraformExecutionException;
import team.syndicate.terraform.engine.terraform.executor.pipeline.TerraformPipeLine;
import team.syndicate.terraform.engine.terraform.executor.pipeline.TerraformPipeLineExecutor;
import team.syndicate.terraform.engine.terraform.executor.task.ITerraformTaskExecutor;
import team.syndicate.terraform.engine.terraform.executor.task.provider.TerraformTaskExecutorProviderConfiguration;
import team.syndicate.terraform.engine.terraform.integration.IContextExtension;
import team.syndicate.terraform.engine.terraform.integration.TerraformPipeLineContext;
import team.syndicate.terraform.engine.terraform.integration.manager.ITerraformFileManager;
import team.syndicate.terraform.engine.terraform.integration.manager.ITerraformPipeLineResultObserver;
import team.syndicate.terraform.engine.terraform.integration.manager.ITerraformSensitiveVariableManager;
import team.syndicate.terraform.engine.terraform.integration.manager.ITerraformTemplateDownloader;
import team.syndicate.terraform.engine.terraform.integration.manager.ITerraformTemplateInfoManager;
import team.syndicate.terraform.engine.terraform.integration.model.ITerraformStackInfo;
import team.syndicate.terraform.engine.terraform.integration.model.ITerraformTemplateInfo;
import team.syndicate.terraform.engine.terraform.integration.model.TemplateStatus;
import team.syndicate.terraform.engine.terraform.integration.model.TerraformTemplateUpdateContext;
import team.syndicate.terraform.engine.terraform.integration.model.TerraformTemplateVariable;
import team.syndicate.terraform.engine.terraform.integration.model.TerraformUserVariable;
import team.syndicate.terraform.engine.terraform.integration.task.ExecuteTerraformTaskRequest;
import team.syndicate.terraform.engine.terraform.util.JsonUtils;
import team.syndicate.terraform.engine.terraform.util.Utils;
import team.syndicate.terraform.engine.terraform.variable.context.IContextVariableResolver;
import team.syndicate.terraform.engine.terraform.variable.prefix.IGenerativeTerraformVariablePrefixHandler;
import team.syndicate.terraform.engine.terraform.variable.prefix.ITerraformVariablePrefixHandler;
import team.syndicate.terraform.engine.utils.CollectionUtils;
import team.syndicate.terraform.engine.utils.FileUtils;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.SequenceInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public abstract class AbstractTerraformTaskExecutor implements ITerraformTaskExecutor<Void> {

    protected final Logger logger = LoggerFactory.getLogger(getClass());

    private static final byte[] NEWLINE_BYTES = System.lineSeparator().getBytes(StandardCharsets.UTF_8);
    private static final byte[] EXECUTION_LOG_HEADER_BYTES = "Execution log:".concat(System.lineSeparator()).getBytes(StandardCharsets.UTF_8);
    private static final byte[] ERROR_LOG_HEADER_BYTES = "Error: ".concat(System.lineSeparator()).getBytes(StandardCharsets.UTF_8);

    protected final ITerraformTemplateInfoManager templateInfoManager;
    protected final ITerraformFileManager fileManager;
    protected final ITerraformTemplateDownloader templateProvider;
    protected final ITerraformSensitiveVariableManager sensitiveVariableManager;
    private final ITerraformPipeLineResultObserver pipelineResultObserver;
    private final Map<String, IContextVariableResolver> contextVariableResolvers;
    protected final Collection<ITerraformVariablePrefixHandler> variablePrefixHandlers;
    private final Collection<IGenerativeTerraformVariablePrefixHandler> generativeVariablePrefixHandlers;
    private final String workingDirectory;

    protected AbstractTerraformTaskExecutor(TerraformTaskExecutorProviderConfiguration configuration) {
        this.templateInfoManager = configuration.getTemplateInfoManager();
        this.fileManager = configuration.getFileManager();
        this.templateProvider = configuration.getTemplateProvider();
        this.sensitiveVariableManager = configuration.getSensitiveVariableManager();
        this.pipelineResultObserver = configuration.getPipeLineResultObserver();
        this.contextVariableResolvers = configuration.getContextVariableResolvers();
        this.variablePrefixHandlers = configuration.getVariablePrefixHandlers();
        this.generativeVariablePrefixHandlers = variablePrefixHandlers.stream()
                .filter(IGenerativeTerraformVariablePrefixHandler.class::isInstance)
                .map(IGenerativeTerraformVariablePrefixHandler.class::cast)
                .toList();
        this.workingDirectory = configuration.getWorkingDirectory();
    }

    @Override
    public Void executeTask(final ExecuteTerraformTaskRequest taskRequest) {
        final String tenantName = taskRequest.getTenantName();
        final String templateName = taskRequest.getTemplateName();
        final String stackId = taskRequest.getStackId();
        final IContextExtension contextExtension = taskRequest.getContextExtension();

        final TerraformPipeLineContext context = gatherContext(tenantName, templateName, stackId, contextExtension);

        // update template status as task execution has started
        beforePipeLine(context);

        // setup execution directory
        final File executionDirectory = setupExecutionDirectory(context);

        final Map<IConsoleCommand, ConsoleCommandResult> pipeLineResults = new LinkedHashMap<>();
        try {
            // download tf template to execution directory
            final File templateDirectory = downloadTemplateFile(context, executionDirectory);

            // generate backend file
            generateBackendFile(templateDirectory);

            // generate var file
            final boolean acceptOptional = generateVarFile(context, templateDirectory, taskRequest);

            downloadTerraformFilesForExecution(context, templateDirectory);

            // run terraform pipeline
            TerraformPipeLine pipeLine = getExecutionPipeLine(templateDirectory, context);
            TerraformPipeLineExecutor.executePipeline(pipeLine, acceptOptional, pipeLineResults);

            // check result of pipeline execution
            boolean success = pipeLineResults.values().stream()
                    .allMatch(ConsoleCommandResult::isSuccessful);

            // save tf files
            saveTerraformExecutionFiles(context, templateDirectory);

            if (!success) {
                logger.warn("PipeLine execution was not successful");
                onFailure(context, pipeLineResults);
                return null;
            }
            // update template state
            onSuccess(context, pipeLineResults);
        } catch (Exception e) {
            logger.error("An error occurred during pipeline execution: {}", e.getMessage(), e);
            onError(e, context, pipeLineResults);
        } finally {
            // cleanup execution directory
            cleanupExecutionDirectory(executionDirectory);
            // todo: if template/tenant directory is empty, it may be cleaned up as well
            logger.info("Execution is complete: tenant={}, template={}, stackId={}", tenantName, templateName, stackId);
        }
        return null;
    }

    protected TerraformPipeLineContext gatherContext(final String tenantName, final String templateName,
                                                     final String stackId, final IContextExtension contextExtension) {
        final ITerraformTemplateInfo terraformTemplate = getTerraformTemplate(tenantName, templateName, contextExtension);
        return new TerraformPipeLineContext(tenantName, terraformTemplate, contextExtension);
    }

    protected ITerraformTemplateInfo getTerraformTemplate(final String tenantName, final String templateName,
                                                          final IContextExtension contextExtension) {
        return templateInfoManager.getTemplateInfo(tenantName, templateName, contextExtension)
                .orElseThrow(() -> new TemplateNotFoundException(
                        String.format("Template '%s' not found for tenant %s", templateName, tenantName)));
    }

    private void downloadTerraformFilesForExecution(final TerraformPipeLineContext context, final File executionDirectory) {
        final Set<String> fileNames = getFilesForExecution(context);
        if (fileNames.isEmpty()) {
            return;
        }

        logger.info("Files for execution: {}", fileNames);
        for (String fileName : fileNames) {
            try {
                fileManager.downloadExecutionFile(context, fileName, executionDirectory);
            } catch (Exception e) {
                logger.error("Failed to download execution file {}. Reason: {}", fileName, e.getMessage());
            }
        }
    }

    private File setupExecutionDirectory(final TerraformPipeLineContext context) {
        logger.info("Initializing execution directory...");
        final String executionDirectoryPath = Utils.getExecutionDirectoryPath(workingDirectory, context);
        final File executionDirectory = new File(executionDirectoryPath);
        if (executionDirectory.exists()) {
            // todo: clean any files that could left after previous execution
        } else {
            logger.info("Creating directory...");
            boolean directoryCreated = executionDirectory.mkdirs();
            logger.info("Creation status: {}", directoryCreated);
        }

        if (!executionDirectory.exists()) {
            throw new TerraformExecutionException("Failed to initialize execution directory");
        }

        logger.info("Execution directory has been initialized");
        return executionDirectory;
    }

    protected File downloadTemplateFile(final TerraformPipeLineContext context, final File executionDirectory) {
        logger.info("Downloading template file...");
        try {
            File templateDirectory = templateProvider.downloadTemplate(context, executionDirectory);
            logger.info("Template file has been downloaded");
            return templateDirectory;
        } catch (Exception e) {
            throw new TerraformExecutionException("Failed to download template file. Reason: " + e.getMessage(), e);
        }
    }

    private void generateBackendFile(final File executionDirectory) {
        logger.info("Generating local backend file...");
        try {
            Files.write(Paths.get(executionDirectory.getAbsolutePath(), Utils.BACKEND_FILE),
                    Utils.BACKEND_FILE_CONTENT.getBytes(),
                    StandardOpenOption.CREATE);
            logger.info("Backend file was created");
        } catch (IOException e) {
            throw new TerraformExecutionException("Failed to setup local backend file", e);
        }
    }

    private boolean generateVarFile(final TerraformPipeLineContext context, final File executionDirectory,
                                    final ExecuteTerraformTaskRequest task) {
        logger.info("Generating var file...");
        final Map<String, TerraformUserVariable> variables = gatherVariables(context, task);
        if (variables == null || variables.isEmpty()) {
            logger.info("There are no variables provided");
            return false;
        }

        final Map<String, Object> collectedVariables = collectVariableValues(context, variables);
        final String varFileContent = JsonUtils.convertToJson(collectedVariables);
        try {
            Files.write(Paths.get(executionDirectory.getAbsolutePath(), Utils.VAR_FILE),
                    varFileContent.getBytes(), StandardOpenOption.CREATE);
            logger.info("Var file was created");
            return true;
        } catch (IOException e) {
            throw new TerraformExecutionException("Failed to generate var file", e);
        }
    }

    protected abstract Map<String, TerraformUserVariable> gatherVariables(final TerraformPipeLineContext context,
                                                                          final ExecuteTerraformTaskRequest task);

    protected void fillVariables(final ITerraformTemplateInfo template,
                                 final Map<String, TerraformUserVariable> gatheredUserVariables,
                                 final ExecuteTerraformTaskRequest task) {
        fillContextVariables(template, gatheredUserVariables, task);
        fillPrefixedVariables(template, gatheredUserVariables);
    }

    private void fillContextVariables(final ITerraformTemplateInfo template,
                                      final Map<String, TerraformUserVariable> gatheredUserVariables,
                                      final ExecuteTerraformTaskRequest task) {
        fillGenerativeVariables(template, gatheredUserVariables,
                (templateVariable, userValue) -> {
                    final String variableName = templateVariable.getName();
                    final IContextVariableResolver contextVariableResolver = contextVariableResolvers.get(variableName);
                    final boolean accept = Optional.ofNullable(contextVariableResolver)
                            .map(resolver -> resolver.accept(variableName, templateVariable.getType(),
                                    getTemplateVariableValue(templateVariable), userValue))
                            .orElse(false);
                    if (accept) {
                        return contextVariableResolver;
                    }
                    return null;
                },
                IContextVariableResolver::resolve, task);
    }

    private void fillPrefixedVariables(final ITerraformTemplateInfo template,
                                       final Map<String, TerraformUserVariable> gatheredUserVariables) {
        fillGenerativeVariables(template, gatheredUserVariables,
                (templateVariable, userValue) -> generativeVariablePrefixHandlers.stream()
                        .filter(handler -> handler.accept(templateVariable.getName(), templateVariable.getType(),
                                getTemplateVariableValue(templateVariable), userValue))
                        .findFirst()
                        .orElse(null),
                (variablePrefixHandler, task) -> variablePrefixHandler.generateValue(), null);
    }

    private <T> void fillGenerativeVariables(final ITerraformTemplateInfo template,
                                             final Map<String, TerraformUserVariable> gatheredUserVariables,
                                             final BiFunction<TerraformTemplateVariable, Object, T> resolverFunction,
                                             final BiFunction<T, ExecuteTerraformTaskRequest, Object> getValueFunction,
                                             final ExecuteTerraformTaskRequest task) {
        final Map<String, TerraformTemplateVariable> templateVariablesMap = template.getTemplateVariables();
        if (CollectionUtils.isEmpty(templateVariablesMap)) {
            return;
        }

        final Collection<TerraformTemplateVariable> templateVariables = templateVariablesMap.values().stream()
                .filter(variable -> !variable.isSecured() && Objects.isNull(variable.getDefaultValue()))
                .toList();
        for (final TerraformTemplateVariable templateVariable : templateVariables) {
            final String variableName = templateVariable.getName();
            final Object userValue = getUserVariableValue(variableName, gatheredUserVariables);
            final T resolver = resolverFunction.apply(templateVariable, userValue);
            Optional.ofNullable(resolver)
                    .map(res -> getValueFunction.apply(res, task))
                    .map(value -> new TerraformUserVariable().withName(variableName).withType(templateVariable.getType()).withValue(value))
                    .ifPresent(variable -> gatheredUserVariables.put(variableName, variable));
        }
    }

    private Object getTemplateVariableValue(final TerraformTemplateVariable templateVariable) {
        if (templateVariable.isSecured()) {
            return Optional.empty();
        }
        return templateVariable.getDefaultValue();
    }

    private Object getUserVariableValue(final String variableName,
                                        final Map<String, TerraformUserVariable> gatheredUserVariables) {
        final TerraformUserVariable userVariable = gatheredUserVariables.get(variableName);
        if (userVariable == null) {
            return null;
        }
        if (userVariable.isSecured()) {
            return Optional.empty();
        }
        return userVariable.getValue();
    }

    private Map<String, Object> collectVariableValues(final TerraformPipeLineContext context,
                                                      final Map<String, TerraformUserVariable> variables) {
        final boolean containsSecuredVariables = variables.values().stream()
                .anyMatch(TerraformUserVariable::isSecured);
        if (!containsSecuredVariables) {
            return variables.values().stream()
                    .collect(Collectors.toMap(TerraformUserVariable::getName, TerraformUserVariable::getValue));
        }

        final Map<String, Object> secrets = getSecuredValues(context);
        final Map<String, Object> variableValues = HashMap.newHashMap(variables.size());
        for (Map.Entry<String, TerraformUserVariable> entry : variables.entrySet()) {
            final String variableName = entry.getKey();
            final TerraformUserVariable variable = entry.getValue();
            if (!variable.isSecured()) {
                variableValues.put(variableName, variable.getValue());
            } else {
                final Object value = secrets.get(variableName);
                variableValues.put(variableName, value);
            }
        }
        return variableValues;
    }

    protected Map<String, Object> getSecuredValues(final TerraformPipeLineContext context) {
        final ITerraformTemplateInfo template = context.getTemplate();
        return sensitiveVariableManager.getPredefinedSecrets(template);
    }

    private void saveTerraformExecutionFiles(final TerraformPipeLineContext context, final File executionDirectory) {
        final Set<String> filesForSync = getFilesForSync(context);
        if (filesForSync.isEmpty()) {
            return;
        }

        logger.info("Files for sync: {}", filesForSync);
        for (String fileName : filesForSync) {
            try {
                fileManager.saveExecutionFile(context, fileName, executionDirectory);
            } catch (Exception e) {
                logger.error("Failed to save execution file {}. Reason: {}", fileName, e.getMessage());
            }
        }
    }

    private void cleanupExecutionDirectory(final File executionDirectory) {
        logger.info("Cleaning execution directory: {}", executionDirectory.getAbsolutePath());
        try (Stream<Path> walk = Files.walk(executionDirectory.toPath())) {
            walk.sorted(Comparator.reverseOrder())
                    .forEach(this::deleteFile);
        } catch (Exception e) {
            logger.error("Failed to cleanup execution directory. Reason: {}", e.getMessage(), e);
        }
    }

    private void deleteFile(final Path filePath) {
        try {
            Files.delete(filePath);
        } catch (Exception e) {
            logger.error("Failed to delete file {}", filePath.getFileName(), e);
        }
    }

    protected Void saveExecutionLogs(final TerraformPipeLineContext context,
                                     final ConsoleCommandResult commandResult) {
        try {
            return saveLogs(context, commandResult);
        } catch (IOException e) {
            logger.error("Failed to save execution logs. Reason: {}", e.getMessage(), e);
            return null;
        }
    }

    private Void saveLogs(final TerraformPipeLineContext context,
                          final ConsoleCommandResult commandResult) throws IOException {

        final IConsoleCommand command = commandResult.getCommand();
        List<InputStream> streams = new ArrayList<>();
        try {
            long totalSize = collectDataStreams(commandResult, streams);
            if (totalSize > 0) {
                try (InputStream combinedStream = new SequenceInputStream(Collections.enumeration(streams))) {
                    fileManager.saveExecutionLog(context, command.getName(), combinedStream, totalSize);
                }
            } else {
                fileManager.saveExecutionLog(context, command.getName(), InputStream.nullInputStream(), 0);
            }
        } catch (IOException e) {
            streams.forEach(stream -> {
                try {
                    stream.close();
                } catch (IOException ex) {
                    logger.warn("Failed to close stream. Reason: {}", ex.getMessage(), ex);
                }
            });
            throw e;
        }
        return null;
    }

    private long collectDataStreams(final ConsoleCommandResult commandResult,
                                    final List<InputStream> streams) throws IOException {
        long totalSize = 0;
        final Path outputPath = commandResult.getOutputFilePath();
        final Path errorPath = commandResult.getErrorFilePath();

        if (FileUtils.isFileNotEmpty(outputPath)) {
            streams.add(new ByteArrayInputStream(EXECUTION_LOG_HEADER_BYTES));
            streams.add(Files.newInputStream(outputPath));
            streams.add(new ByteArrayInputStream(NEWLINE_BYTES));

            totalSize += EXECUTION_LOG_HEADER_BYTES.length;
            totalSize += Files.size(outputPath);
            totalSize += NEWLINE_BYTES.length;
        }

        if (FileUtils.isFileNotEmpty(errorPath)) {
            streams.add(new ByteArrayInputStream(ERROR_LOG_HEADER_BYTES));
            streams.add(Files.newInputStream(errorPath));

            totalSize += ERROR_LOG_HEADER_BYTES.length;
            totalSize += Files.size(errorPath);
        }
        return totalSize;
    }

    protected void updateStatus(final TerraformPipeLineContext context, final TemplateStatus newStatus) {
        updateStatus(context, newStatus, null);
    }

    protected void updateStatus(final TerraformPipeLineContext context,
                                final TemplateStatus newStatus,
                                final String errorMessage) {
        final ITerraformTemplateInfo template = context.getTemplate();
        final TerraformTemplateUpdateContext updateContext = new TerraformTemplateUpdateContext()
                .withNewStatus(newStatus)
                .withNewErrorMessage(errorMessage);
        templateInfoManager.updateTemplate(template, updateContext);
    }

    protected void updateStatusAndInfrastructureModification(final TerraformPipeLineContext context) {
        final ITerraformStackInfo stackInfo = context.getStack();
        final ITerraformTemplateInfo template = context.getTemplate();
        final TerraformTemplateUpdateContext updateContext = new TerraformTemplateUpdateContext()
                .withNewStatus(stackInfo.getStatus())
                .withNewErrorMessage(stackInfo.getErrorMessage())
                .withNewStackModificationTimestamp(stackInfo.getLastModificationTimestamp());
        templateInfoManager.updateTemplate(template, updateContext);
    }

    protected abstract void beforePipeLine(final TerraformPipeLineContext context);

    protected abstract Set<String> getFilesForExecution(final TerraformPipeLineContext context);

    protected abstract TerraformPipeLine getExecutionPipeLine(final File executionDirectory, final TerraformPipeLineContext context);

    private void onFailure(final TerraformPipeLineContext context,
                           final Map<IConsoleCommand, ConsoleCommandResult> pipeLineResults) {
        final String failureMessage = Utils.extractPipelineError(pipeLineResults);
        handlePipeLineFailure(context, pipeLineResults, failureMessage);
        pipelineResultObserver.onPipeLineFinished(context, ITerraformPipeLineResultObserver.PipeLineStatus.FAILURE);
    }

    protected abstract void handlePipeLineFailure(final TerraformPipeLineContext context,
                                                  final Map<IConsoleCommand, ConsoleCommandResult> pipeLineResults,
                                                  final String failureMessage);

    private void onSuccess(final TerraformPipeLineContext context,
                           final Map<IConsoleCommand, ConsoleCommandResult> pipeLineResults) {
        handlePipeLineSuccess(context, pipeLineResults);
        pipelineResultObserver.onPipeLineFinished(context, ITerraformPipeLineResultObserver.PipeLineStatus.SUCCESS);
    }

    protected abstract void handlePipeLineSuccess(final TerraformPipeLineContext context,
                                                  final Map<IConsoleCommand, ConsoleCommandResult> pipeLineResults);

    private void onError(final Exception e, final TerraformPipeLineContext context,
                         final Map<IConsoleCommand, ConsoleCommandResult> pipeLineResults) {
        handlePipeLineError(e, context, pipeLineResults);
        pipelineResultObserver.onPipeLineFinished(context, ITerraformPipeLineResultObserver.PipeLineStatus.ERROR);
    }

    protected boolean saveExecutionLogsIfInitFailed(final TerraformPipeLineContext context,
                                                    final Map<IConsoleCommand, ConsoleCommandResult> pipeLineResults) {
        if (CollectionUtils.isEmpty(pipeLineResults) || pipeLineResults.size() > 1) {
            return false;
        }

        final ConsoleCommandResult initResult = pipeLineResults.get(TerraformCommand.INIT);
        if (initResult.isSuccessful()) {
            return false;
        }

        saveExecutionLogs(context, initResult);
        return true;
    }

    protected abstract void handlePipeLineError(final Exception e, final TerraformPipeLineContext context,
                                                final Map<IConsoleCommand, ConsoleCommandResult> pipeLineResults);

    protected abstract Set<String> getFilesForSync(TerraformPipeLineContext context);
}

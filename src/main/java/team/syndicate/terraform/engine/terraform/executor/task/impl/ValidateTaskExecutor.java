package team.syndicate.terraform.engine.terraform.executor.task.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import team.syndicate.terraform.engine.terraform.command.ConsoleCommandResult;
import team.syndicate.terraform.engine.terraform.command.IConsoleCommand;
import team.syndicate.terraform.engine.terraform.command.TerraformCommand;
import team.syndicate.terraform.engine.terraform.command.VarExtractorCommand;
import team.syndicate.terraform.engine.terraform.exception.VariableValidationException;
import team.syndicate.terraform.engine.terraform.executor.pipeline.TerraformPipeLine;
import team.syndicate.terraform.engine.terraform.executor.pipeline.TerraformPipeLineCommand;
import team.syndicate.terraform.engine.terraform.executor.task.provider.TerraformTaskExecutorProviderConfiguration;
import team.syndicate.terraform.engine.terraform.integration.TerraformPipeLineContext;
import team.syndicate.terraform.engine.terraform.integration.model.ITerraformTemplateInfo;
import team.syndicate.terraform.engine.terraform.integration.model.TemplateStatus;
import team.syndicate.terraform.engine.terraform.integration.model.TerraformTemplateUpdateContext;
import team.syndicate.terraform.engine.terraform.integration.model.TerraformTemplateVariable;
import team.syndicate.terraform.engine.terraform.integration.model.TerraformUserVariable;
import team.syndicate.terraform.engine.terraform.integration.model.TerraformVariableType;
import team.syndicate.terraform.engine.terraform.integration.task.ExecuteTerraformTaskRequest;
import team.syndicate.terraform.engine.terraform.util.JsonUtils;
import team.syndicate.terraform.engine.terraform.util.TerraformTemplateVariableParser;
import team.syndicate.terraform.engine.terraform.util.Utils;
import team.syndicate.terraform.engine.terraform.variable.prefix.ITerraformVariablePrefixHandler;
import team.syndicate.terraform.engine.utils.FileUtils;

import java.io.File;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

public class ValidateTaskExecutor extends AbstractTerraformTaskExecutor {

    private static final String VARIABLE_VALIDATION_ACTIVITY = "VALIDATE_VARS";

    public ValidateTaskExecutor(TerraformTaskExecutorProviderConfiguration configuration) {
        super(configuration);
    }

    @Override
    public void beforePipeLine(final TerraformPipeLineContext context) {
        logger.info("Start validating template {}", context.getTemplateId());
        updateStatus(context, TemplateStatus.VALIDATING);
    }

    @Override
    protected Set<String> getFilesForExecution(final TerraformPipeLineContext context) {
        return Collections.emptySet();
    }

    @Override
    protected TerraformPipeLine getExecutionPipeLine(final File executionDirectory, final TerraformPipeLineContext context) {
        final TerraformPipeLineCommand init = new TerraformPipeLineCommand(TerraformCommand.INIT);
        final TerraformPipeLineCommand validate = new TerraformPipeLineCommand(TerraformCommand.VALIDATE, super::saveExecutionLogs);
        final TerraformPipeLineCommand extractVariables = new TerraformPipeLineCommand(VarExtractorCommand.EXTRACT_VARS, super::saveExecutionLogs);
        final TerraformPipeLineCommand extractProviders = new TerraformPipeLineCommand(VarExtractorCommand.EXTRACT_PROVIDERS, super::saveExecutionLogs);
        return new TerraformPipeLine(executionDirectory, context, Arrays.asList(init, validate, extractVariables, extractProviders));
    }

    @Override
    protected void handlePipeLineFailure(final TerraformPipeLineContext context,
                                         final Map<IConsoleCommand, ConsoleCommandResult> pipeLineResults,
                                         final String failureMessage) {
        updateStatus(context, TemplateStatus.INVALID, failureMessage);
    }

    @Override
    protected void handlePipeLineSuccess(final TerraformPipeLineContext context,
                                         final Map<IConsoleCommand, ConsoleCommandResult> pipeLineResults) {
        final ITerraformTemplateInfo terraformTemplate = context.getTemplate();
        final Map<String, TerraformTemplateVariable> templateVariables = fillVariables(terraformTemplate, pipeLineResults);
        final Set<String> providers = fillProviders(pipeLineResults);
        final TerraformTemplateUpdateContext updateContext = new TerraformTemplateUpdateContext()
                .withNewTemplateVariables(templateVariables)
                .withNewProviders(providers);
        try {
            validateUserVariables(terraformTemplate, templateVariables);
            final Map<String, TerraformUserVariable> userVariables = handleUserVariablesSecurity(terraformTemplate, templateVariables);
            updateContext.withNewUserVariables(userVariables)
                    .withNewStatus(TemplateStatus.VALID);
            templateInfoManager.updateTemplate(terraformTemplate, updateContext);
        } catch (VariableValidationException e) {
            templateInfoManager.updateTemplate(terraformTemplate, updateContext);
            throw e;
        }
    }

    @Override
    protected void handlePipeLineError(final Exception e, final TerraformPipeLineContext context,
                                       final Map<IConsoleCommand, ConsoleCommandResult> pipeLineResults) {
        saveExecutionLogsIfInitFailed(context, pipeLineResults);
        final String errorMessage = Utils.extractErrorMessage(e);
        if (e instanceof VariableValidationException) {
            logger.error("Variable validation error occurred: {}", errorMessage);
            fileManager.saveExecutionLog(context, VARIABLE_VALIDATION_ACTIVITY, errorMessage);
            updateStatus(context, TemplateStatus.INVALID, errorMessage);
        } else {
            updateStatus(context, TemplateStatus.FAILED_TO_VALIDATE, errorMessage);
        }
    }

    @Override
    protected Set<String> getFilesForSync(TerraformPipeLineContext context) {
        return Collections.singleton(Utils.LOCK_FILE);
    }

    private Map<String, TerraformTemplateVariable> fillVariables(final ITerraformTemplateInfo terraformTemplate,
                                                                 final Map<IConsoleCommand, ConsoleCommandResult> pipeLineResults) {
        final ConsoleCommandResult consoleCommandResult = pipeLineResults.get(VarExtractorCommand.EXTRACT_VARS);
        final Path outputFilePath = consoleCommandResult.getOutputFilePath();
        if (FileUtils.isFileEmpty(outputFilePath)) {
            return Collections.emptyMap();
        }
        final Map<String, TerraformTemplateVariable> templateVariables =
                TerraformTemplateVariableParser.parseVariableExtractionOutput(outputFilePath);
        templateVariables.values().forEach(this::validateTemplateVariable);
        return secureSensitiveVariables(terraformTemplate, templateVariables);
    }

    private void validateTemplateVariable(final TerraformTemplateVariable templateVariable) {
        if (Objects.nonNull(templateVariable.getDefaultValue())) {
            return;
        }

        final String variableName = templateVariable.getName();
        final Collection<ITerraformVariablePrefixHandler> handlers = variablePrefixHandlers.stream()
                .filter(handler -> handler.accept(variableName))
                .toList();
        handlers.forEach(handler -> handler.validate(templateVariable, handlers));
    }

    private Map<String, TerraformTemplateVariable> secureSensitiveVariables(final ITerraformTemplateInfo terraformTemplate,
                                                                            final Map<String, TerraformTemplateVariable> templateVariables) {
        if (Utils.isEmpty(templateVariables)) {
            return Collections.emptyMap();
        }
        final Map<String, TerraformTemplateVariable> securedVariables = HashMap.newHashMap(templateVariables.size());
        final Map<String, Object> secrets = new HashMap<>();
        for (Map.Entry<String, TerraformTemplateVariable> entry : templateVariables.entrySet()) {
            final String variableName = entry.getKey();
            final TerraformTemplateVariable variable = entry.getValue();
            if (!variable.isSensitive()) {
                securedVariables.put(variableName, variable);
            } else {
                Object defaultValue = variable.getDefaultValue();
                if (Objects.isNull(defaultValue)) {
                    securedVariables.put(variableName, variable);
                    continue;
                }
                secrets.put(variableName, defaultValue);
                variable.secure();
                securedVariables.put(variableName, variable);
            }
        }
        if (Utils.isNotEmpty(secrets)) {
            sensitiveVariableManager.saveTemplateSecrets(terraformTemplate, secrets);
        } else {
            sensitiveVariableManager.deleteTemplateSecrets(terraformTemplate);
        }
        return securedVariables;
    }

    private Set<String> fillProviders(final Map<IConsoleCommand, ConsoleCommandResult> pipeLineResults) {
        final ConsoleCommandResult consoleCommandResult = pipeLineResults.get(VarExtractorCommand.EXTRACT_PROVIDERS);
        final Path outputFilePath = consoleCommandResult.getOutputFilePath();
        if (FileUtils.isFileEmpty(outputFilePath)) {
            return Collections.emptySet();
        }
        final Map<String, Object> providersMap = JsonUtils.parseJson(outputFilePath.toFile(), new TypeReference<>() {});
        return providersMap.keySet();
    }

    private void validateUserVariables(final ITerraformTemplateInfo terraformTemplate,
                                       final Map<String, TerraformTemplateVariable> templateVariables) {
        final Map<String, TerraformUserVariable> userVariables = terraformTemplate.getUserVariables();
        if (Utils.isEmpty(userVariables)) {
            return;
        }
        if (Utils.isEmpty(templateVariables)) {
            throw new VariableValidationException("Template contains no declared variables, predefined user variables can not be used");
        }

        final Set<String> templateVariableNames = templateVariables.keySet();
        for (Map.Entry<String, TerraformUserVariable> entry : userVariables.entrySet()) {
            final String userVariableName = entry.getKey();
            final TerraformUserVariable userVariable = entry.getValue();

            assertVariableDeclared(userVariableName, templateVariableNames);
            final TerraformTemplateVariable terraformTemplateVariable = templateVariables.get(userVariableName);
            assertVariableTypeCompatible(userVariable, terraformTemplateVariable);
        }
    }

    private void assertVariableDeclared(final String variableName, final Set<String> templateVariableNames) {
        if (!templateVariableNames.contains(variableName)) {
            throw new VariableValidationException(String.format("Variable '%s' is not declared in the template", variableName));
        }
    }

    private void assertVariableTypeCompatible(final TerraformUserVariable userVariable,
                                              final TerraformTemplateVariable templateVariable) {
        final TerraformVariableType templateVariableType = templateVariable.getType();
        if (!templateVariableType.isCompatible(userVariable.getType(), userVariable.getValue())) {
            throw new VariableValidationException(String.format("Predefined variable '%s' type %s is not compatible with declared in template %s",
                    templateVariable.getName(), userVariable.getType(), templateVariableType));
        }
    }

    private Map<String, TerraformUserVariable> handleUserVariablesSecurity(final ITerraformTemplateInfo terraformTemplate,
                                                                           final Map<String, TerraformTemplateVariable> templateVariables) {
        final Map<String, TerraformUserVariable> userVariables = terraformTemplate.getUserVariables();
        if (Utils.isEmpty(userVariables)) {
            sensitiveVariableManager.deletePredefinedSecrets(terraformTemplate);
            return Collections.emptyMap();
        }
        final Set<String> sensitiveVariableNames = templateVariables.values().stream()
                .filter(TerraformTemplateVariable::isSensitive)
                .map(TerraformTemplateVariable::getName)
                .collect(Collectors.toSet());

        final Set<String> alreadySecuredUserVariableNames = userVariables.entrySet().stream()
                .filter(entry -> entry.getValue().isSecured())
                .map(Map.Entry::getKey)
                .collect(Collectors.toSet());

        final Set<String> variableNamesToUnsecure = new HashSet<>(alreadySecuredUserVariableNames);
        variableNamesToUnsecure.removeAll(sensitiveVariableNames);
        final Set<String> variableNamesToSecure = new HashSet<>(sensitiveVariableNames);
        variableNamesToSecure.retainAll(userVariables.keySet());
        variableNamesToSecure.removeAll(alreadySecuredUserVariableNames);
        if (Utils.isEmpty(variableNamesToUnsecure) && Utils.isEmpty(variableNamesToSecure)) {
            return userVariables;
        }

        final Map<String, Object> predefinedSecrets = sensitiveVariableManager.getPredefinedSecrets(terraformTemplate);
        for (String variableNameToUnsecure : variableNamesToUnsecure) {
            final TerraformUserVariable userVariable = userVariables.get(variableNameToUnsecure);
            final Object value = predefinedSecrets.get(variableNameToUnsecure);
            userVariable.unsecure(value);
        }
        for (String variableNameToSecure : variableNamesToSecure) {
            final TerraformUserVariable userVariable = userVariables.get(variableNameToSecure);
            predefinedSecrets.put(variableNameToSecure, userVariable.getValue());
            userVariable.secure();
        }

        predefinedSecrets.keySet().removeAll(variableNamesToUnsecure);
        if (Utils.isEmpty(predefinedSecrets)) {
            sensitiveVariableManager.deletePredefinedSecrets(terraformTemplate);
        } else {
            sensitiveVariableManager.savePredefinedSecrets(terraformTemplate, predefinedSecrets);
        }

        return userVariables;
    }

    @Override
    protected Map<String, TerraformUserVariable> gatherVariables(final TerraformPipeLineContext context,
                                                                 final ExecuteTerraformTaskRequest task) {
        return Collections.emptyMap();
    }
}

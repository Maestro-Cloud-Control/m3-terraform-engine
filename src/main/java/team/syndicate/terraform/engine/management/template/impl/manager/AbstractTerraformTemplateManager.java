package team.syndicate.terraform.engine.management.template.impl.manager;

import org.slf4j.Logger;
import team.syndicate.terraform.engine.management.exception.ManagementException;
import team.syndicate.terraform.engine.management.interfaces.model.ITenantInfo;
import team.syndicate.terraform.engine.management.interfaces.model.ITerraformEngineTemplateInfo;
import team.syndicate.terraform.engine.management.interfaces.model.RabbitMqTerraformMessageSenderContext;
import team.syndicate.terraform.engine.management.interfaces.service.ITerraformEngineStackInfoService;
import team.syndicate.terraform.engine.management.interfaces.service.ITerraformEngineTemplateInfoService;
import team.syndicate.terraform.engine.management.interfaces.service.ITerraformEngineTemplateLockService;
import team.syndicate.terraform.engine.management.model.CreateOrUpdateTerraformTemplateParams;
import team.syndicate.terraform.engine.management.model.DeleteTerraformTemplateResult;
import team.syndicate.terraform.engine.management.model.TerraformEngineTemplateUpdateContext;
import team.syndicate.terraform.engine.management.model.TerraformTemplateCreationData;
import team.syndicate.terraform.engine.management.model.TerraformTemplateInProgressTask;
import team.syndicate.terraform.engine.management.model.TerraformTemplateLockInfo;
import team.syndicate.terraform.engine.management.model.internal.TenantInfo;
import team.syndicate.terraform.engine.management.paas.internal.SupportsPaasRegistration;
import team.syndicate.terraform.engine.management.rabbit.IRabbitMqTerraformMessageSender;
import team.syndicate.terraform.engine.management.rabbit.IRabbitMqTerraformMessageSenderContextResolver;
import team.syndicate.terraform.engine.management.template.ITerraformTemplateStorageManager;
import team.syndicate.terraform.engine.management.template.internal.ITerraformTemplateInternalStorageCaller;
import team.syndicate.terraform.engine.management.util.TerraformInternalStoragePathUtils;
import team.syndicate.terraform.engine.management.util.TerraformTemplateTaskValidator;
import team.syndicate.terraform.engine.terraform.integration.IContextExtension;
import team.syndicate.terraform.engine.terraform.integration.SystemContextExtension;
import team.syndicate.terraform.engine.terraform.integration.TerraformPipeLineContext;
import team.syndicate.terraform.engine.terraform.integration.model.ITerraformStackInfo;
import team.syndicate.terraform.engine.terraform.integration.model.ITerraformTemplateInfo;
import team.syndicate.terraform.engine.terraform.integration.model.TemplateFormat;
import team.syndicate.terraform.engine.terraform.integration.model.TemplateStatus;
import team.syndicate.terraform.engine.terraform.integration.model.TerraformTemplateStorageInfo;
import team.syndicate.terraform.engine.terraform.integration.model.TerraformTemplateUpdateContext;
import team.syndicate.terraform.engine.terraform.integration.model.TerraformTemplateVariable;
import team.syndicate.terraform.engine.terraform.integration.model.TerraformUserVariable;
import team.syndicate.terraform.engine.terraform.integration.task.ExecuteTerraformTaskRequest;
import team.syndicate.terraform.engine.terraform.integration.task.TerraformTask;
import team.syndicate.terraform.engine.utils.CollectionUtils;
import team.syndicate.terraform.engine.utils.StringUtils;
import team.syndicate.terraform.engine.vault.ITerraformVariableSecretManager;

import java.io.File;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public abstract class AbstractTerraformTemplateManager
        implements ITerraformTemplateStorageManager, SupportsPaasRegistration {

    protected static final String CHANGE_STORAGE_TYPE_ERROR_MESSAGE = "Template %s already added with storage type %s. " +
            "The change of storage type is prohibited";
    private static final Pattern TEMPLATE_NAME_PATTERN = Pattern.compile("^[\\w+!\\-_.*'()]{2,128}$");
    private static final String INVALID_TEMPLATE_NAME_ERROR_MESSAGE = "The length of name should be between 2 and 128 symbols. " +
            "The following characters are safe for use in template names: " +
            "0-9, a-z, A-Z, !, -, _, ., *, ', (, )";

    protected final ITerraformTemplateInternalStorageCaller internalStorageCaller;
    private final ITerraformEngineTemplateInfoService templateInfoManager;
    private final ITerraformEngineStackInfoService stackInfoManager;
    private final IRabbitMqTerraformMessageSenderContextResolver terraformMessageSenderContextResolver;
    protected final IRabbitMqTerraformMessageSender terraformMessageSender;
    private final ITerraformVariableSecretManager secretManager;
    private final ITerraformEngineTemplateLockService lockService;

    protected AbstractTerraformTemplateManager(ITerraformEngineTemplateInfoService templateInfoManager,
                                               ITerraformEngineStackInfoService stackInfoManager,
                                               ITerraformTemplateInternalStorageCaller internalStorageCaller,
                                               Optional<IRabbitMqTerraformMessageSenderContextResolver> terraformMessageSenderContextResolver,
                                               IRabbitMqTerraformMessageSender terraformMessageSender,
                                               ITerraformVariableSecretManager secretManager,
                                               Optional<ITerraformEngineTemplateLockService> lockService) {
        this.templateInfoManager = templateInfoManager;
        this.stackInfoManager = stackInfoManager;
        this.internalStorageCaller = internalStorageCaller;
        this.terraformMessageSenderContextResolver = terraformMessageSenderContextResolver.orElse(null);
        this.terraformMessageSender = terraformMessageSender;
        this.secretManager = secretManager;
        this.lockService = lockService.orElse(null);
    }

    @Override
    public ITerraformEngineTemplateInfo createTemplate(final ITenantInfo tenant, final String owner,
                                                       final CreateOrUpdateTerraformTemplateParams params) {
        final TerraformTemplateCreationData terraformTemplateDto = new TerraformTemplateCreationData()
                .withTemplateName(params.getTemplateName())
                .withDescription(params.getDescription())
                .withTenantName(tenant.getName())
                .withTenantDisplayName(tenant.getDisplayName())
                .withCloud(tenant.getCloud())
                .withStatus(TemplateStatus.PENDING_VALIDATION)
                .withFormat(TemplateFormat.HCL)
                .withOwner(owner)
                .withMultiStack(params.isMultiStack())
                .withMetadata(params.getMetadata());
        return createTemplateInternal(terraformTemplateDto, owner, params);
    }

    @Override
    public ITerraformEngineTemplateInfo createSystemTemplate(final String cloud,
                                                             final CreateOrUpdateTerraformTemplateParams params) {
        final String basePath = TerraformInternalStoragePathUtils.getSystemTemplateBasePath(params.getMetadata());
        if (StringUtils.isBlank(basePath)) {
            throw new ManagementException("basePath should be specified in metadata for system templates");
        }

        final TerraformTemplateCreationData terraformTemplateDto = new TerraformTemplateCreationData()
                .withTemplateName(params.getTemplateName())
                .withDescription(params.getDescription())
                .withCloud(cloud)
                .withStatus(TemplateStatus.PENDING_VALIDATION)
                .withFormat(TemplateFormat.HCL)
                .withOwner("SYSTEM")
                .withMultiStack(params.isMultiStack())
                .withSystem(true)
                .withMetadata(params.getMetadata());

        return createTemplateInternal(terraformTemplateDto, "SYSTEM", params);
    }

    private ITerraformEngineTemplateInfo createTemplateInternal(final TerraformTemplateCreationData terraformTemplateDto,
                                                                final String requester,
                                                                final CreateOrUpdateTerraformTemplateParams params) {

        final String templateName = terraformTemplateDto.getTemplateName();
        validateTemplateName(templateName);
        validateParameters(null, params);

        final ITerraformEngineTemplateInfo template = templateInfoManager.create(terraformTemplateDto);
        getLogger().info("Template {} info created", templateName);

        final TerraformPredefinedVariablesSecret predefinedVariablesSecret;
        final TerraformTemplateStorageInfo storageInfo;
        try {
            predefinedVariablesSecret = securePredefinedVariables(template, params.getVariables());
            storageInfo = handleStorageConfiguration(template, params);
        } catch (Exception e) {
            templateInfoManager.delete(template.getTemplateId());
            throw e;
        }

        final ExecuteTerraformTaskRequest terraformTaskRequest = buildTaskRequestForTemplate(
                template, requester, TerraformTask.VALIDATE, null);
        final TerraformTemplateUpdateContext updateContext = new TerraformEngineTemplateUpdateContext()
                .withNewStorageInfo(storageInfo)
                .withNewTask(new TerraformTemplateInProgressTask(terraformTaskRequest.getId(), TerraformTask.VALIDATE))
                .withNewUserVariables(predefinedVariablesSecret.securedPredefinedVariables);
        templateInfoManager.updateTemplate(template, updateContext);
        sendTerraformTask(terraformTaskRequest, template.getMetadata());
        getLogger().info("Terraform task for template {} validation was submitted", templateName);

        return template;
    }

    private void validateTemplateName(final String providedName) {
        final Matcher matcher = TEMPLATE_NAME_PATTERN.matcher(providedName);
        if (!matcher.matches()) {
            throw new ManagementException(INVALID_TEMPLATE_NAME_ERROR_MESSAGE);
        }
    }

    protected abstract void validateParameters(final ITerraformTemplateInfo template,
                                               final CreateOrUpdateTerraformTemplateParams params);

    private TerraformPredefinedVariablesSecret securePredefinedVariables(final ITerraformTemplateInfo template,
                                                                         final Map<String, TerraformUserVariable> predefinedVariables) {
        if (CollectionUtils.isEmpty(predefinedVariables)) {
            return new TerraformPredefinedVariablesSecret(-1, Collections.emptyMap());
        }

        final Map<String, TerraformUserVariable> securedPredefinedVariables = HashMap.newHashMap(predefinedVariables.size());
        final Map<String, Object> secrets = new HashMap<>();
        for (Map.Entry<String, TerraformUserVariable> entry : predefinedVariables.entrySet()) {
            final String variableName = entry.getKey();
            final TerraformUserVariable variable = entry.getValue();
            secrets.put(variableName, variable.getValue());
            variable.secure();
            securedPredefinedVariables.put(variableName, variable);
        }
        final int secretVersion = secretManager.savePredefinedSecrets(template.getTemplateId(), secrets);
        return new TerraformPredefinedVariablesSecret(secretVersion, securedPredefinedVariables);
    }

    private TerraformTemplateStorageInfo handleStorageConfiguration(final ITerraformTemplateInfo terraformTemplate,
                                                                    final CreateOrUpdateTerraformTemplateParams params) {
        try {
            return configureStorage(terraformTemplate, params);
        } catch (Exception e) {
            secretManager.deletePredefinedSecrets(terraformTemplate.getTemplateId());
            throw e;
        }
    }

    protected abstract TerraformTemplateStorageInfo configureStorage(final ITerraformTemplateInfo terraformTemplate,
                                                                     final CreateOrUpdateTerraformTemplateParams params);

    @Override
    public ITerraformEngineTemplateInfo updateTemplate(final ITerraformEngineTemplateInfo existingTemplate,
                                                       final String requester,
                                                       final CreateOrUpdateTerraformTemplateParams params) {
        final TerraformTemplateLockInfo templateLock = getTemplateLock(existingTemplate);
        TerraformTemplateTaskValidator.assertTaskAllowed(existingTemplate, templateLock, requester, TerraformTask.VALIDATE);

        return updateTemplateInternal(existingTemplate, requester, params);
    }

    @Override
    public ITerraformEngineTemplateInfo updateSystemTemplate(final ITerraformEngineTemplateInfo existingTemplate,
                                                             final CreateOrUpdateTerraformTemplateParams params) {
        if (!existingTemplate.isSystem()) {
            throw new ManagementException(String.format("Template %s is not a system template and cannot be updated with this method",
                    existingTemplate.getName()));
        }
        final String templateBasePath = TerraformInternalStoragePathUtils.getSystemTemplateBasePath(existingTemplate);
        final String paramsBasePath = TerraformInternalStoragePathUtils.getSystemTemplateBasePath(params.getMetadata());
        if (!Objects.equals(templateBasePath, paramsBasePath)) {
            throw new ManagementException(String.format("The change of basePath for system template is prohibited. " +
                    "Existing basePath: %s, provided basePath: %s", templateBasePath, paramsBasePath));
        }

        return updateTemplateInternal(existingTemplate, "SYSTEM", params);
    }

    private ITerraformEngineTemplateInfo updateTemplateInternal(final ITerraformEngineTemplateInfo existingTemplate,
                                                                final String requester,
                                                                final CreateOrUpdateTerraformTemplateParams params) {
        validateParameters(existingTemplate, params);

        final boolean hasSecuredPredefinedVariables = existingTemplate.getUserVariables().values().stream()
                .anyMatch(TerraformUserVariable::isSecured);
        final TerraformPredefinedVariablesSecret predefinedVariablesSecret = securePredefinedVariables(
                existingTemplate, params.getVariables());

        final TerraformTemplateStorageInfo newStorageInfo;
        try {
            newStorageInfo = updateStorageContent(existingTemplate, params);
        } catch (Exception e) {
            rollbackPredefinedSecrets(existingTemplate, predefinedVariablesSecret);
            throw e;
        }

        final ExecuteTerraformTaskRequest terraformTaskRequest = buildTaskRequestForTemplate(
                existingTemplate, requester, TerraformTask.VALIDATE, null);
        final TerraformTemplateUpdateContext updateContext = new TerraformEngineTemplateUpdateContext()
                .withNewStorageInfo(newStorageInfo)
                .withNewTask(new TerraformTemplateInProgressTask(terraformTaskRequest.getId(), TerraformTask.VALIDATE))
                .withNewUserVariables(predefinedVariablesSecret.securedPredefinedVariables)
                .withNewStatus(TemplateStatus.PENDING_VALIDATION)
                .withUpdateLasModificationTimestamp()
                .withNewMetadata(params.getMetadata());
        templateInfoManager.updateTemplate(existingTemplate, updateContext);
        sendTerraformTask(terraformTaskRequest, params.getMetadata());
        getLogger().info("Terraform task for template {} validation was submitted", existingTemplate.getName());

        if (hasSecuredPredefinedVariables && !predefinedVariablesSecret.hasSecuredPredefinedVariables()) {
            cleanupPredefinedSecrets(existingTemplate);
        }

        return existingTemplate;
    }

    protected abstract TerraformTemplateStorageInfo updateStorageContent(final ITerraformEngineTemplateInfo existingTemplate,
                                                                         final CreateOrUpdateTerraformTemplateParams params);

    private void rollbackPredefinedSecrets(final ITerraformTemplateInfo template,
                                           final TerraformPredefinedVariablesSecret predefinedVariablesSecret) {
        if (!predefinedVariablesSecret.hasSecuredPredefinedVariables()) {
            return;
        }

        final boolean hasOldPredefinedSecrets = template.getUserVariables().values().stream()
                .anyMatch(TerraformUserVariable::isSecured);
        if (hasOldPredefinedSecrets) {
            try {
                secretManager.deletePredefinedSecrets(template.getTemplateId(), predefinedVariablesSecret.secretVersion);
            } catch (Exception e) {
                getLogger().error("Failed to rollback predefined secrets for template {}. Reason: {}",
                        template.getTemplateId(), e.getMessage());
                final TerraformTemplateUpdateContext updateContext = new TerraformEngineTemplateUpdateContext()
                        .withNewStatus(TemplateStatus.CORRUPTED);
                templateInfoManager.updateTemplate(template, updateContext);
            }
        } else {
            cleanupPredefinedSecrets(template);
        }
    }

    private void cleanupPredefinedSecrets(final ITerraformTemplateInfo template) {
        try {
            secretManager.deletePredefinedSecrets(template.getTemplateId());
        } catch (Exception e) {
            getLogger().error("Failed to clean up predefined secrets for template {}. Reason: {}",
                    template.getTemplateId(), e.getMessage());
        }
    }

    @Override
    public void planTemplate(final ITerraformEngineTemplateInfo template, final String requester,
                             final Map<String, TerraformUserVariable> requestVariables) {
        planTemplate(template, requester, requestVariables, false);
    }

    protected void planTemplate(final ITerraformEngineTemplateInfo template, final String requester,
                                final Map<String, TerraformUserVariable> requestVariables, final boolean autoTask) {
        final TerraformTemplateLockInfo templateLock = getTemplateLock(template);
        TerraformTemplateTaskValidator.assertTaskAllowed(template, templateLock, requester, TerraformTask.PLAN, autoTask);
        ExecuteTerraformTaskRequest terraformTaskRequest = buildTaskRequest(template, requester, TerraformTask.PLAN, requestVariables);
        final TerraformTemplateUpdateContext updateContext = new TerraformEngineTemplateUpdateContext()
                .withNewTask(new TerraformTemplateInProgressTask(terraformTaskRequest.getId(), TerraformTask.PLAN))
                .withNewStatus(TemplateStatus.PENDING_PLANNING);
        templateInfoManager.updateTemplate(template, updateContext);
        sendTerraformTask(terraformTaskRequest, template.getMetadata());
        getLogger().info("Terraform task for template {} planning was submitted", template.getName());
    }

    @Override
    public void applyTemplate(final ITerraformEngineTemplateInfo template, final String requester,
                              final Map<String, TerraformUserVariable> requestVariables) {
        applyTemplate(template, requester, requestVariables, false);
    }

    @Override
    public void applyTemplate(final ITenantInfo tenantInfo,
                              final ITerraformEngineTemplateInfo template,
                              final String stackId,
                              final String requester,
                              final Map<String, TerraformUserVariable> requestVariables,
                              final IContextExtension contextExtension) {
        applyTemplate(tenantInfo, template, stackId, requester, requestVariables, false, contextExtension);
    }

    protected void applyTemplate(final ITerraformEngineTemplateInfo template,
                                 final String requester,
                                 final Map<String, TerraformUserVariable> requestVariables,
                                 final boolean autoTask) {
        final ITenantInfo tenantInfo = new TenantInfo(template.getTenantName(), template.getTenantDisplayName(), template.getCloud());
        this.applyTemplate(tenantInfo, template, null, requester, requestVariables, autoTask, null);
    }

    protected void applyTemplate(final ITenantInfo tenantInfo,
                                 final ITerraformEngineTemplateInfo template,
                                 final String stackId,
                                 final String requester,
                                 final Map<String, TerraformUserVariable> requestVariables,
                                 final boolean autoTask,
                                 final IContextExtension contextExtension) {
        final TerraformTemplateLockInfo templateLock = getTemplateLock(template);
        TerraformTemplateTaskValidator.assertTaskAllowed(template, templateLock, requester, TerraformTask.APPLY, autoTask);

        final ITerraformStackInfo stack = Optional.ofNullable(stackId)
                .map(id -> stackInfoManager.findByTemplateName(tenantInfo.getName(), template.getName(), id)
                        .orElseThrow(() -> new ManagementException(String.format("Terraform stack %s not found", stackId))))
                .orElse(null);

        final ExecuteTerraformTaskRequest terraformTaskRequest = buildTaskRequest(tenantInfo, template, stack, requester,
                TerraformTask.APPLY, requestVariables, contextExtension);
        final TerraformTemplateUpdateContext updateContext = new TerraformEngineTemplateUpdateContext()
                .withNewTask(new TerraformTemplateInProgressTask(terraformTaskRequest.getId(), TerraformTask.APPLY));
        if (!template.isMultiStack()) {
            updateContext.withNewStatus(TemplateStatus.PENDING_PLANNING);
            templateInfoManager.updateTemplate(template, updateContext);
            stackInfoManager.getSingleStack(template)
                    .ifPresent(terraformStack -> stackInfoManager.updateStackStatus(terraformStack, TemplateStatus.PENDING_PLANNING));
        } else {
            templateInfoManager.updateTemplate(template, updateContext);
        }
        sendTerraformTask(terraformTaskRequest, template.getMetadata());
        getLogger().info("Terraform task for template {} applying was submitted", template.getName());
    }

    @Override
    public void destroyTemplateStack(final ITerraformEngineTemplateInfo template, final String stackId, final String requester) {
        final ITerraformStackInfo stack = resolveStack(stackId, template.getTenantName(), template.getName());
        final ITenantInfo tenantInfo = new TenantInfo(template.getTenantName(), template.getTenantDisplayName(), template.getCloud());
        destroyTemplateStack(tenantInfo, template, stack, requester, null);
    }

    @Override
    public void destroyTemplateStack(final ITenantInfo tenantInfo,
                                     final ITerraformEngineTemplateInfo template,
                                     final ITerraformStackInfo stack,
                                     final String requester,
                                     final IContextExtension contextExtension) {
        final TerraformTemplateLockInfo templateLock = getTemplateLock(template);
        TerraformTemplateTaskValidator.assertTaskAllowed(template, templateLock, requester, stack, TerraformTask.DESTROY);
        ExecuteTerraformTaskRequest terraformTaskRequest = buildTaskRequest(tenantInfo, template, stack,
                requester, TerraformTask.DESTROY, null, contextExtension);
        stackInfoManager.updateStackStatus(stack, TemplateStatus.PENDING_DESTROY);
        if (!template.isMultiStack()) {
            final TerraformTemplateUpdateContext updateContext = new TerraformEngineTemplateUpdateContext()
                    .withNewTask(new TerraformTemplateInProgressTask(terraformTaskRequest.getId(), TerraformTask.DESTROY))
                    .withNewStatus(TemplateStatus.PENDING_DESTROY);
            templateInfoManager.updateTemplate(template, updateContext);
        }
        sendTerraformTask(terraformTaskRequest, template.getMetadata());
        getLogger().info("Terraform task for stack {} destroying was submitted", stack.getStackId());
    }

    private ITerraformStackInfo resolveStack(final String stackId, final String tenantName,
                                             final String templateName) {
        if (StringUtils.isNotBlank(stackId)) {
            return stackInfoManager.findByTemplateName(tenantName, templateName, stackId)
                    .orElseThrow(() -> new ManagementException(String.format("Terraform stack %s not found", stackId)));
        }

        Collection<ITerraformStackInfo> templateStacks = stackInfoManager.findByTemplateName(tenantName, templateName);
        if (CollectionUtils.isEmpty(templateStacks)) {
            throw new ManagementException(String.format("Template %s has no stacks to destroy", templateName));
        }
        if (templateStacks.size() > 1) {
            throw new ManagementException(String.format("Template %s has multiple stacks, specify stackId to destroy", templateName));
        }

        return templateStacks.iterator().next();
    }

    private void sendTerraformTask(final ExecuteTerraformTaskRequest terraformTaskRequest,
                                   final Map<String, Object> metadata) {
        final RabbitMqTerraformMessageSenderContext senderContext = getSenderContext(metadata);
        terraformMessageSender.send(senderContext, terraformTaskRequest);
    }

    protected RabbitMqTerraformMessageSenderContext getSenderContext(Map<String, Object> metadata) {
        return Optional.ofNullable(terraformMessageSenderContextResolver)
                .flatMap(resolver -> resolver.resolve(metadata))
                .orElse(null);
    }

    private ExecuteTerraformTaskRequest buildTaskRequest(final ITerraformTemplateInfo template,
                                                         final String requester,
                                                         final TerraformTask task) {
        return buildTaskRequest(template, requester, task, null);
    }

    private ExecuteTerraformTaskRequest buildTaskRequest(final ITerraformTemplateInfo template,
                                                         final String requester,
                                                         final TerraformTask task,
                                                         final Map<String, TerraformUserVariable> variables) {
        final ITenantInfo tenantInfo = new TenantInfo(template.getTenantName(), template.getTenantDisplayName(), template.getCloud());
        return buildTaskRequest(tenantInfo, template, null, requester, task, variables, null);
    }

    private ExecuteTerraformTaskRequest buildTaskRequest(final ITenantInfo tenantInfo,
                                                         final ITerraformTemplateInfo template,
                                                         final ITerraformStackInfo stack,
                                                         final String requester,
                                                         final TerraformTask task,
                                                         final Map<String, TerraformUserVariable> variables,
                                                         final IContextExtension contextExtension) {
        return new ExecuteTerraformTaskRequest()
                .withCloud(tenantInfo.getCloud())
                .withTenantName(tenantInfo.getName())
                .withTenantDisplayName(tenantInfo.getDisplayName())
                .withTemplateName(template.getName())
                .withTemplateId(template.getTemplateId())
                .withStackId(Optional.ofNullable(stack).map(ITerraformStackInfo::getStackId).orElse(null))
                .withRequester(requester)
                .withTask(task)
                .withVariables(variables)
                .withContextExtension(contextExtension);
    }

    private ExecuteTerraformTaskRequest buildSystemTaskRequest(final ITerraformTemplateInfo template,
                                                               final ITerraformStackInfo stack,
                                                               final TerraformTask task,
                                                               final Map<String, TerraformUserVariable> variables,
                                                               final SystemContextExtension contextExtension) {
        return new ExecuteTerraformTaskRequest()
                .withCloud(template.getCloud())
                .withTemplateName(template.getName())
                .withTemplateId(template.getTemplateId())
                .withStackId(Optional.ofNullable(stack).map(ITerraformStackInfo::getStackId).orElse(null))
                .withRequester("SYSTEM")
                .withTask(task)
                .withVariables(variables)
                .withContextExtension(contextExtension);
    }

    private ExecuteTerraformTaskRequest buildTaskRequestForTemplate(final ITerraformEngineTemplateInfo template,
                                                                    final String requester,
                                                                    final TerraformTask task,
                                                                    final Map<String, TerraformUserVariable> variables) {
        if (template.isSystem()) {
            final String basePath = TerraformInternalStoragePathUtils.getSystemTemplateBasePath(template);
            return buildSystemTaskRequest(template, null, task, variables, new SystemContextExtension(basePath));
        }
        return buildTaskRequest(template, requester, task, variables);
    }

    @Override
    public DeleteTerraformTemplateResult deleteTemplate(final ITerraformEngineTemplateInfo template) {
        String templateName = template.getName();
        String tenantName = template.getTenantName();

        final TerraformTemplateLockInfo templateLock = getTemplateLock(template);
        if (TerraformTemplateTaskValidator.isTemplateLocked(templateLock)) {
            return new DeleteTerraformTemplateResult(false,
                    String.format("Template is locked by %s and can't be removed", templateLock.getRequester()));
        }
        Collection<ITerraformStackInfo> stacks = stackInfoManager.findByTemplateName(tenantName, templateName);
        if (CollectionUtils.isNotEmpty(stacks)) {
            return new DeleteTerraformTemplateResult(false,
                    String.format("Terraform template '%s' can't be removed. There are some stacks that were applied from this template", templateName));
        }

        boolean tasksInProgress = CollectionUtils.isNotEmpty(template.getTasksInProgress());
        if (tasksInProgress) {
            return new DeleteTerraformTemplateResult(false,
                    String.format("Terraform template '%s' is processing now, deletion is prohibited", templateName));
        }

        clearStorageContent(template);
        clearVariableSecrets(template);
        templateInfoManager.delete(template.getTemplateId());
        Optional.ofNullable(templateLock).ifPresent(lock -> lockService.deleteTemplateLock(template));
        return new DeleteTerraformTemplateResult(true, String.format("Terraform template '%s' was deleted successfully", templateName));
    }

    @Override
    public DeleteTerraformTemplateResult forceDeleteTemplate(final ITerraformEngineTemplateInfo template) {
        final TerraformTemplateLockInfo templateLock = getTemplateLock(template);
        clearStorageContent(template);
        clearVariableSecrets(template);
        templateInfoManager.delete(template.getTemplateId());
        deleteStacks(template);
        Optional.ofNullable(templateLock).ifPresent(lock -> lockService.deleteTemplateLock(template));
        return new DeleteTerraformTemplateResult(true,
                String.format("Terraform template '%s' was deleted successfully", template.getName()));
    }

    protected abstract void clearStorageContent(final ITerraformTemplateInfo template);

    private void clearVariableSecrets(final ITerraformTemplateInfo template) {
        final boolean hasSecuredTemplateVariables = template.getTemplateVariables().values().stream()
                .anyMatch(TerraformTemplateVariable::isSecured);
        if (hasSecuredTemplateVariables) {
            secretManager.deleteTemplateSecrets(template.getTemplateId());
        }
        final boolean hasSecuredPredefinedVariables = template.getUserVariables().values().stream()
                .anyMatch(TerraformUserVariable::isSecured);
        if (hasSecuredPredefinedVariables) {
            secretManager.deletePredefinedSecrets(template.getTemplateId());
        }
    }

    private void deleteStacks(final ITerraformEngineTemplateInfo template) {
        Collection<ITerraformStackInfo> stacks;
        if (template.isSystem()) {
            stacks = stackInfoManager.findByTemplateId(template.getTemplateId());
            // todo additionally need to clean storage stack info
        } else {
            stacks = stackInfoManager.findByTemplateName(template.getTenantName(), template.getName());
        }
        stacks.forEach(stackInfoManager::deleteStack);
    }

    @Override
    public File downloadTemplate(final TerraformPipeLineContext context, final File targetDirectory) {
        ITerraformStackInfo stack = context.getStack();
        if (stack != null && !context.isFreshTemplateCopyRequired()) {
            internalStorageCaller.downloadStackTemplateCopy(context, targetDirectory);
            return getTemplateFile(targetDirectory, stack.getSubDirectory());
        }

        return downloadTemplateFromStorage(context, targetDirectory);
    }

    protected File getTemplateFile(File targetDirectory, String subDirectory) {
        if (StringUtils.isBlank(subDirectory)) {
            return targetDirectory;
        }

        Path templateDirectoryPath = Paths.get(targetDirectory.getAbsolutePath(), subDirectory);
        return templateDirectoryPath.toFile();
    }

    @Override
    public boolean lockTemplate(final ITerraformEngineTemplateInfo template,
                                final String lockDescription,
                                final Date expiration,
                                final String requester) {
        assertLockSupported();
        return lockService.lockTemplate(template, lockDescription, expiration, requester);
    }

    @Override
    public boolean unlockTemplate(final ITerraformEngineTemplateInfo template,
                                  final String lockDescription,
                                  final String requester) {
        assertLockSupported();
        return lockService.unlockTemplate(template, lockDescription, requester);
    }

    @Override
    public boolean prolongTemplateLock(final ITerraformEngineTemplateInfo template,
                                       final String lockDescription,
                                       final Date expiration,
                                       final String requester) {
        assertLockSupported();
        return lockService.prolongTemplateLock(template, lockDescription, expiration, requester);
    }

    @Override
    public TerraformTemplateLockInfo getTemplateLock(final ITerraformEngineTemplateInfo template) {
        return Optional.ofNullable(lockService).map(service -> service.getTemplateLock(template)).orElse(null);
    }

    private void assertLockSupported() {
        if (lockService == null) {
            throw new ManagementException("Lock is not supported");
        }
    }

    @Override
    public void copyTemplateAsPaasBase(final ITerraformTemplateInfo terraformTemplate, final String serviceName) {
        final String executionDirectoryPath = TerraformInternalStoragePathUtils.getPaasBaseExecutionDirectoryPath(terraformTemplate, serviceName);
        copyPaasBaseTemplateToInternalStorage(terraformTemplate, serviceName);
        internalStorageCaller.copyExecutionFiles(terraformTemplate, executionDirectoryPath);
    }

    protected abstract void copyPaasBaseTemplateToInternalStorage(final ITerraformTemplateInfo terraformTemplate,
                                                                  final String serviceName);

    @Override
    public void deletePaasTemplateBase(final ITerraformTemplateInfo terraformTemplate, final String serviceName) {
        internalStorageCaller.deletePaasTemplateBase(terraformTemplate, serviceName);
    }

    protected abstract File downloadTemplateFromStorage(final TerraformPipeLineContext context, final File targetDirectory);

    protected abstract Logger getLogger();

    private static class TerraformPredefinedVariablesSecret {
        private final int secretVersion;
        private final Map<String, TerraformUserVariable> securedPredefinedVariables;

        public TerraformPredefinedVariablesSecret(int secretVersion, Map<String,
                TerraformUserVariable> securedPredefinedVariables) {
            this.secretVersion = secretVersion;
            this.securedPredefinedVariables = securedPredefinedVariables;
        }

        public boolean hasSecuredPredefinedVariables() {
            return securedPredefinedVariables.values().stream().anyMatch(TerraformUserVariable::isSecured);
        }
    }
}

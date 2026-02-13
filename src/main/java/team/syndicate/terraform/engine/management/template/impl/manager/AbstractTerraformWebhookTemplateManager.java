package team.syndicate.terraform.engine.management.template.impl.manager;

import team.syndicate.terraform.engine.management.exception.ManagementException;
import team.syndicate.terraform.engine.management.interfaces.model.ITerraformEngineTemplateInfo;
import team.syndicate.terraform.engine.management.interfaces.service.ITerraformEngineStackInfoService;
import team.syndicate.terraform.engine.management.interfaces.service.ITerraformEngineTemplateInfoService;
import team.syndicate.terraform.engine.management.interfaces.service.ITerraformEngineTemplateLockService;
import team.syndicate.terraform.engine.management.interfaces.webhook.IApiUrlProvider;
import team.syndicate.terraform.engine.management.model.CreateOrUpdateTerraformTemplateParams;
import team.syndicate.terraform.engine.management.model.internal.WebHookAction;
import team.syndicate.terraform.engine.management.rabbit.IRabbitMqTerraformMessageSender;
import team.syndicate.terraform.engine.management.rabbit.IRabbitMqTerraformMessageSenderContextResolver;
import team.syndicate.terraform.engine.management.template.internal.ITerraformTemplateInternalStorageCaller;
import team.syndicate.terraform.engine.management.webhook.SupportsTerraformWebhook;
import team.syndicate.terraform.engine.management.webhook.processor.ITerraformWebhookProcessor;
import team.syndicate.terraform.engine.management.webhook.processor.ITerraformWebhookProcessorProvider;
import team.syndicate.terraform.engine.terraform.integration.model.ITerraformTemplateInfo;
import team.syndicate.terraform.engine.terraform.integration.model.TerraformTemplateStorageInfo;
import team.syndicate.terraform.engine.vault.ITerraformVariableSecretManager;

import java.util.Collections;
import java.util.Map;
import java.util.Optional;

public abstract class AbstractTerraformWebhookTemplateManager extends AbstractTerraformTemplateManager implements SupportsTerraformWebhook {

    private final ITerraformWebhookProcessorProvider webhookProcessorProvider;
    protected final IApiUrlProvider apiUrlProvider;

    protected AbstractTerraformWebhookTemplateManager(ITerraformEngineTemplateInfoService templateInfoManager,
                                                      ITerraformEngineStackInfoService stackInfoManager,
                                                      ITerraformTemplateInternalStorageCaller internalStorageCaller,
                                                      Optional<IRabbitMqTerraformMessageSenderContextResolver> terraformMessageSenderResolver,
                                                      IRabbitMqTerraformMessageSender terraformMessageSender,
                                                      ITerraformVariableSecretManager variableSecretManager,
                                                      Optional<ITerraformEngineTemplateLockService> lockService,
                                                      ITerraformWebhookProcessorProvider webhookProcessorProvider,
                                                      IApiUrlProvider apiUrlProvider) {
        super(templateInfoManager, stackInfoManager, internalStorageCaller, terraformMessageSenderResolver, terraformMessageSender, variableSecretManager, lockService);
        this.webhookProcessorProvider = webhookProcessorProvider;
        this.apiUrlProvider = apiUrlProvider;
    }

    @Override
    protected void validateParameters(final ITerraformTemplateInfo template,
                                      final CreateOrUpdateTerraformTemplateParams params) {
        final boolean multiStackTemplate = Optional.ofNullable(template)
                .map(ITerraformTemplateInfo::isMultiStack)
                .orElse(params.isMultiStack());

        final CreateOrUpdateTerraformTemplateParams.SupportWebhookStorageInfo webhookStorageInfo = getWebhookStorageInfo(params);
        final String webhookActionString = webhookStorageInfo.getWebHookAction();
        final WebHookAction webHookAction = WebHookAction.fromValue(webhookActionString);
        if (multiStackTemplate && !webHookAction.isAvailableForMultiStack()) {
            throw new IllegalStateException("Webhook action can not be executed for multi stack template");
        }
    }

    @Override
    protected TerraformTemplateStorageInfo configureStorage(final ITerraformTemplateInfo terraformTemplate,
                                                            final CreateOrUpdateTerraformTemplateParams params) {
        final TerraformTemplateStorageInfo storageInfo = validateStorageInfo(params);
        saveStorageCredentials(terraformTemplate, params);
        try {
            final Long webhookId = createWebhook(terraformTemplate, params);
            Optional.ofNullable(webhookId)
                    .ifPresent(id -> storageInfo.getStorageParams().put(TerraformTemplateStorageInfo.Fields.WEBHOOK_ID, String.valueOf(id)));
        } catch (Exception e) {
            getLogger().error("Failed to setup webhook. Rolling back...");
            deleteStorageCredentials(terraformTemplate, null);
            throw new ManagementException("Failed to setup webhook. " + e.getMessage());
        }
        return storageInfo;
    }

    @Override
    public TerraformTemplateStorageInfo updateStorageContent(final ITerraformEngineTemplateInfo existingTemplate,
                                                             final CreateOrUpdateTerraformTemplateParams params) {
        verifyUpdatePossible(existingTemplate, params);
        final TerraformTemplateStorageInfo newStorageInfo = validateStorageInfo(params);

        final int secretVersion = saveStorageCredentials(existingTemplate, params);

        boolean needToDeleteOldWebhook = needToDeleteOldWebhook(existingTemplate, newStorageInfo);
        boolean needToUpdateExistingWebhook = !needToDeleteOldWebhook &&
                needToUpdateExistingWebhook(existingTemplate.getStorageInfo(), newStorageInfo);
        try {
            if (needToUpdateExistingWebhook) {
                updateExistingWebhook(existingTemplate, newStorageInfo);
            } else {
                final Long newWebhookId = createWebhook(existingTemplate, params);
                Optional.ofNullable(newWebhookId)
                        .ifPresent(id -> newStorageInfo.getStorageParams().put(TerraformTemplateStorageInfo.Fields.WEBHOOK_ID, String.valueOf(id)));
            }
        } catch (Exception e) {
            getLogger().error("Failed to setup webhook. Rolling back...");
            deleteStorageCredentials(existingTemplate, secretVersion);
            throw new ManagementException("Failed to update webhook configuration. " + e.getMessage());
        }

        if (needToDeleteOldWebhook) {
            try {
                deleteWebhook(existingTemplate);
            } catch (Exception e) {
                getLogger().error("Failed to delete old webhook. Reason: {}", e.getMessage());
            }
        }

        return newStorageInfo;
    }

    private boolean needToDeleteOldWebhook(final ITerraformTemplateInfo existingTemplate,
                                           final TerraformTemplateStorageInfo newStorageInfo) {
        final TerraformTemplateStorageInfo oldStorageInfo = existingTemplate.getStorageInfo();
        final String oldWebhookActionString = oldStorageInfo.getStorageParams().get(TerraformTemplateStorageInfo.Fields.WEBHOOK_ACTION);
        final WebHookAction oldWebhookAction = WebHookAction.fromValue(oldWebhookActionString);
        final String newWebhookActionString = newStorageInfo.getStorageParams().get(TerraformTemplateStorageInfo.Fields.WEBHOOK_ACTION);
        final WebHookAction newWebhookAction = WebHookAction.fromValue(newWebhookActionString);
        final ITerraformWebhookProcessor newWebhookProcessor = webhookProcessorProvider.provide(newWebhookAction);
        boolean needToDeleteOldWebhook = newWebhookProcessor.needToDeleteOldWebhook(oldWebhookAction);
        return needToDeleteOldWebhook || needToDeleteOldWebhook(oldStorageInfo, newStorageInfo);
    }

    protected abstract boolean needToDeleteOldWebhook(final TerraformTemplateStorageInfo oldStorageInfo,
                                                      final TerraformTemplateStorageInfo newStorageInfo);

    protected abstract boolean needToUpdateExistingWebhook(final TerraformTemplateStorageInfo oldStorageInfo,
                                                           final TerraformTemplateStorageInfo newStorageInfo);

    protected abstract void updateExistingWebhook(final ITerraformTemplateInfo existingTemplate,
                                                  final TerraformTemplateStorageInfo newStorageInfo);

    private CreateOrUpdateTerraformTemplateParams.SupportWebhookStorageInfo getWebhookStorageInfo(final CreateOrUpdateTerraformTemplateParams params) {
        final CreateOrUpdateTerraformTemplateParams.StorageSpecificInfo storageSpecificInfo = params.getStorageInfo();
        if (storageSpecificInfo instanceof CreateOrUpdateTerraformTemplateParams.SupportWebhookStorageInfo supportWebhookStorageInfo) {
            return supportWebhookStorageInfo;
        }
        throw new IllegalArgumentException("Got malformed terraform template params");
    }

    private Long createWebhook(final ITerraformTemplateInfo terraformTemplate, final CreateOrUpdateTerraformTemplateParams params) {
        final CreateOrUpdateTerraformTemplateParams.SupportWebhookStorageInfo webhookStorageInfo = getWebhookStorageInfo(params);
        final String webhookActionString = webhookStorageInfo.getWebHookAction();
        final WebHookAction webHookAction = WebHookAction.fromValue(webhookActionString);
        final ITerraformWebhookProcessor webhookProcessor = webhookProcessorProvider.provide(webHookAction);
        getLogger().info("Setting up new webhook");
        return webhookProcessor.setupWebhook(this, terraformTemplate, params);
    }

    protected abstract TerraformTemplateStorageInfo validateStorageInfo(final CreateOrUpdateTerraformTemplateParams params);

    protected abstract int saveStorageCredentials(final ITerraformTemplateInfo terraformTemplate,
                                                  final CreateOrUpdateTerraformTemplateParams params);

    protected abstract void deleteStorageCredentials(final ITerraformTemplateInfo terraformTemplateInfo,
                                                     final Integer credentialsVersion);

    public abstract void deleteWebhook(final ITerraformTemplateInfo template,
                                       final TerraformTemplateStorageInfo storageInfo);

    protected abstract void verifyUpdatePossible(final ITerraformTemplateInfo terraformTemplate,
                                                 final CreateOrUpdateTerraformTemplateParams params);

    @Override
    public void handleWebhookCallback(ITerraformEngineTemplateInfo template, String payload, Map<String, String> headers) {
        final TerraformTemplateStorageInfo storageInfo = template.getStorageInfo();
        final Map<String, String> storageParams = storageInfo.getStorageParams();
        final String webhookActionString = storageParams.get(TerraformTemplateStorageInfo.Fields.WEBHOOK_ACTION);
        final WebHookAction webHookAction = WebHookAction.fromValue(webhookActionString);
        getLogger().info("Got webhook callback with {} webhook action", webHookAction);
        final ITerraformWebhookProcessor webhookProcessor = webhookProcessorProvider.provide(webHookAction);
        verifyWebhookCallbackIssuer(template, payload, headers);
        boolean proceedWithAction = validateEvent(template, headers);
        if (proceedWithAction) {
            webhookProcessor.handleWebhookAction(this, template);
        } else {
            getLogger().info("Webhook event does not need to be handled");
        }
    }

    protected abstract void verifyWebhookCallbackIssuer(final ITerraformTemplateInfo template,
                                                        final String payload,
                                                        final Map<String, String> headers);

    protected abstract boolean validateEvent(final ITerraformTemplateInfo template, final Map<String, String> headers);

    @Override
    public void autoPlanTemplate(final ITerraformEngineTemplateInfo template) {
        planTemplate(template, "SYSTEM", Collections.emptyMap(), true);
    }

    @Override
    public void autoApplyTemplate(final ITerraformEngineTemplateInfo template) {
        applyTemplate(template, "SYSTEM", Collections.emptyMap(), true);
    }

    @Override
    protected void clearStorageContent(final ITerraformTemplateInfo template) {
        deleteWebhook(template);
        internalStorageCaller.deleteTemplate(template);
    }
}

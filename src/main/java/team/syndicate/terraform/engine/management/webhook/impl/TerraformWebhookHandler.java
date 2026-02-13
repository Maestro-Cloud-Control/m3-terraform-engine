package team.syndicate.terraform.engine.management.webhook.impl;

import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import team.syndicate.terraform.engine.management.exception.ManagementException;
import team.syndicate.terraform.engine.management.interfaces.model.ITerraformEngineTemplateInfo;
import team.syndicate.terraform.engine.management.interfaces.service.ITerraformEngineTemplateInfoService;
import team.syndicate.terraform.engine.management.webhook.ITerraformWebhookHandler;
import team.syndicate.terraform.engine.management.webhook.IWebhookStorageManagerProvider;
import team.syndicate.terraform.engine.management.webhook.SupportsTerraformWebhook;
import team.syndicate.terraform.engine.terraform.integration.model.TerraformTemplateStorageInfo;
import team.syndicate.terraform.engine.terraform.integration.model.TerraformTemplateStorageType;

import java.util.Map;
import java.util.UUID;

@Service
public class TerraformWebhookHandler implements ITerraformWebhookHandler {

    private final ITerraformEngineTemplateInfoService templateInfoManager;
    private final IWebhookStorageManagerProvider storageManagerProvider;

    @Autowired
    public TerraformWebhookHandler(ITerraformEngineTemplateInfoService templateInfoManager,
                                   IWebhookStorageManagerProvider storageManagerProvider) {
        this.templateInfoManager = templateInfoManager;
        this.storageManagerProvider = storageManagerProvider;
    }

    @Override
    public void handleWebhook(final String payload, final String templateId, final Map<String, String> headers) {
        final ITerraformEngineTemplateInfo template = getTemplate(templateId);
        MDC.put("activity", "webhook callback");
        MDC.put("templateId", template.getTemplateId());
        try {
            handleWebhook(template, payload, headers);
        } finally {
            MDC.clear();
        }
    }

    private void handleWebhook(final ITerraformEngineTemplateInfo template, final String payload, final Map<String, String> headers) {
        final TerraformTemplateStorageInfo storageInfo = template.getStorageInfo();
        final TerraformTemplateStorageType storageType = storageInfo.getStorageType();
        if (!storageType.isSupportWebhook()) {
            throw new IllegalStateException(String.format(
                    "Got webhook callback for template with storage type %s which does not support webhooks", storageType));
        }

        final SupportsTerraformWebhook webhookStorageManager = storageManagerProvider.provideWebhookStorageManager(storageType);
        webhookStorageManager.handleWebhookCallback(template, payload, headers);
    }

    private ITerraformEngineTemplateInfo getTemplate(final String templateId) {
        final boolean templateIdValid = validateTemplateId(templateId);
        if (!templateIdValid) {
            throw new ManagementException("Got malformed template ID: " + templateId);
        }

        return templateInfoManager.find(templateId)
                .orElseThrow(() -> new ManagementException(String.format("Terraform template %s not found", templateId)));
    }

    private boolean validateTemplateId(final String templateId) {
        try {
            UUID.fromString(templateId);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}

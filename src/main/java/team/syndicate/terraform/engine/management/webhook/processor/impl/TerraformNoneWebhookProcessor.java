package team.syndicate.terraform.engine.management.webhook.processor.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import team.syndicate.terraform.engine.management.interfaces.model.ITerraformEngineTemplateInfo;
import team.syndicate.terraform.engine.management.model.CreateOrUpdateTerraformTemplateParams;
import team.syndicate.terraform.engine.management.model.internal.WebHookAction;
import team.syndicate.terraform.engine.management.webhook.SupportsTerraformWebhook;
import team.syndicate.terraform.engine.management.webhook.processor.ITerraformWebhookProcessor;
import team.syndicate.terraform.engine.terraform.integration.model.ITerraformTemplateInfo;

@Service
public class TerraformNoneWebhookProcessor implements ITerraformWebhookProcessor {

    private static final Logger LOG = LoggerFactory.getLogger(TerraformNoneWebhookProcessor.class);

    @Override
    public Long setupWebhook(SupportsTerraformWebhook manager, ITerraformTemplateInfo template, CreateOrUpdateTerraformTemplateParams params) {
        return null;
    }

    @Override
    public boolean needToDeleteOldWebhook(WebHookAction previousWebhookAction) {
        return previousWebhookAction != WebHookAction.NONE;
    }

    @Override
    public void handleWebhookAction(SupportsTerraformWebhook manager, ITerraformEngineTemplateInfo template) {
        LOG.error("Got webhook callback for template {} with NONE webhook action", template.getTemplateId());
    }

    @Override
    public WebHookAction getWebhookAction() {
        return WebHookAction.NONE;
    }
}

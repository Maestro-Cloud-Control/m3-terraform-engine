package team.syndicate.terraform.engine.management.webhook.processor;

import team.syndicate.terraform.engine.management.interfaces.model.ITerraformEngineTemplateInfo;
import team.syndicate.terraform.engine.management.model.CreateOrUpdateTerraformTemplateParams;
import team.syndicate.terraform.engine.management.model.internal.WebHookAction;
import team.syndicate.terraform.engine.management.webhook.SupportsTerraformWebhook;
import team.syndicate.terraform.engine.terraform.integration.model.ITerraformTemplateInfo;

public interface ITerraformWebhookProcessor {

    default Long setupWebhook(SupportsTerraformWebhook manager, ITerraformTemplateInfo template, CreateOrUpdateTerraformTemplateParams params) {
        return manager.setupWebhook(template, params);
    }

    default boolean needToDeleteOldWebhook(WebHookAction previousWebhookAction) {
        return false;
    }

    void handleWebhookAction(SupportsTerraformWebhook manager, ITerraformEngineTemplateInfo template);

    WebHookAction getWebhookAction();
}

package team.syndicate.terraform.engine.management.webhook;

import team.syndicate.terraform.engine.management.interfaces.model.ITerraformEngineTemplateInfo;
import team.syndicate.terraform.engine.management.model.CreateOrUpdateTerraformTemplateParams;
import team.syndicate.terraform.engine.management.template.ITerraformTemplateStorageManager;
import team.syndicate.terraform.engine.terraform.integration.model.ITerraformTemplateInfo;

import java.util.Map;

public interface SupportsTerraformWebhook extends ITerraformTemplateStorageManager {

    Long setupWebhook(ITerraformTemplateInfo template, CreateOrUpdateTerraformTemplateParams params);

    void handleWebhookCallback(ITerraformEngineTemplateInfo template, String payload, Map<String, String> headers);

    void deleteWebhook(ITerraformTemplateInfo template);

    void autoPlanTemplate(ITerraformEngineTemplateInfo template);

    void autoApplyTemplate(ITerraformEngineTemplateInfo template);
}

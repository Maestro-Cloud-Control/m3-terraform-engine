package team.syndicate.terraform.engine.management.interfaces.webhook;

import team.syndicate.terraform.engine.terraform.integration.model.ITerraformTemplateInfo;

public interface IApiUrlProvider {
    String generateWebhookCallbackUrl(ITerraformTemplateInfo terraformTemplate);
}

package team.syndicate.terraform.engine.management.webhook;

import team.syndicate.terraform.engine.terraform.integration.model.TerraformTemplateStorageType;

@FunctionalInterface
public interface IWebhookStorageManagerProvider {

    SupportsTerraformWebhook provideWebhookStorageManager(TerraformTemplateStorageType storageType);

}

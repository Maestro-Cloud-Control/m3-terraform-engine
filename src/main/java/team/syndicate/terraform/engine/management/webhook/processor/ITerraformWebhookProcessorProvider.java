package team.syndicate.terraform.engine.management.webhook.processor;

import team.syndicate.terraform.engine.management.model.internal.WebHookAction;

@FunctionalInterface
public interface ITerraformWebhookProcessorProvider {
    ITerraformWebhookProcessor provide(WebHookAction webHookAction);
}

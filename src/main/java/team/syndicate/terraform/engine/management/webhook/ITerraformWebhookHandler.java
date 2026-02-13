package team.syndicate.terraform.engine.management.webhook;

import java.util.Map;

public interface ITerraformWebhookHandler {
    void handleWebhook(String payload, String templateId, Map<String, String> headers);
}

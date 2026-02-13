package team.syndicate.terraform.engine.management.webhook.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import team.syndicate.terraform.engine.management.webhook.ITerraformWebhookHandler;

import java.util.Map;

@RestController
@RequestMapping("${terraform.webhook.controller.suffix}")
public class TerraformWebhookController {

    private static final Logger LOG = LoggerFactory.getLogger(TerraformWebhookController.class);

    private final ITerraformWebhookHandler webhookHandler;

    @Autowired
    public TerraformWebhookController(ITerraformWebhookHandler webhookHandler) {
        this.webhookHandler = webhookHandler;
    }

    @PostMapping
    public void handleWebhook(@RequestBody String body,
                              @RequestParam("templateId") String templateId,
                              @RequestHeader Map<String, String> headers) {
        try {
            webhookHandler.handleWebhook(body, templateId, headers);
        } catch (Exception e) {
            LOG.error("Failed to handle webhook for template {}. Reason: {}", templateId, e.getMessage());
        }
    }
}

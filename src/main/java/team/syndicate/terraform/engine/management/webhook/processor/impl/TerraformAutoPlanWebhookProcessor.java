package team.syndicate.terraform.engine.management.webhook.processor.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import team.syndicate.terraform.engine.management.exception.ConcurrentActionException;
import team.syndicate.terraform.engine.management.exception.LockedTemplateException;
import team.syndicate.terraform.engine.management.interfaces.model.ITerraformEngineTemplateInfo;
import team.syndicate.terraform.engine.management.interfaces.service.ITerraformEngineTemplateInfoService;
import team.syndicate.terraform.engine.management.model.TerraformEngineTemplateUpdateContext;
import team.syndicate.terraform.engine.management.model.internal.WebHookAction;
import team.syndicate.terraform.engine.management.webhook.SupportsTerraformWebhook;
import team.syndicate.terraform.engine.management.webhook.processor.ITerraformWebhookProcessor;
import team.syndicate.terraform.engine.terraform.integration.model.TemplateStatus;
import team.syndicate.terraform.engine.terraform.integration.model.TerraformTemplateUpdateContext;

@Service
public class TerraformAutoPlanWebhookProcessor implements ITerraformWebhookProcessor {

    private static final Logger LOG = LoggerFactory.getLogger(TerraformAutoPlanWebhookProcessor.class);

    private final ITerraformEngineTemplateInfoService templateInfoService;

    @Autowired
    public TerraformAutoPlanWebhookProcessor(ITerraformEngineTemplateInfoService templateInfoService) {
        this.templateInfoService = templateInfoService;
    }

    @Override
    public void handleWebhookAction(final SupportsTerraformWebhook manager, final ITerraformEngineTemplateInfo template) {
        try {
            manager.autoPlanTemplate(template);
        } catch (LockedTemplateException e) {
            final TerraformTemplateUpdateContext updateContext = new TerraformEngineTemplateUpdateContext()
                    .withNewStatus(TemplateStatus.FAILED_TO_PLAN);
            templateInfoService.updateTemplate(template, updateContext);
            LOG.warn(String.format("Template %s is locked", template.getTemplateId()));
        } catch (ConcurrentActionException e) {
            final TerraformEngineTemplateUpdateContext updateContext = new TerraformEngineTemplateUpdateContext()
                    .withNewAutoTask(getWebhookAction().name());
            templateInfoService.updateTemplate(template, updateContext);
            LOG.info("Webhook action 'plan' was queued for execution");
        }
    }

    @Override
    public WebHookAction getWebhookAction() {
        return WebHookAction.AUTO_PLAN;
    }
}

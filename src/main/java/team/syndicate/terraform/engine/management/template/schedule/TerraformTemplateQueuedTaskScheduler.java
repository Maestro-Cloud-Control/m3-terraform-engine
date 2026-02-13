package team.syndicate.terraform.engine.management.template.schedule;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import team.syndicate.terraform.engine.management.interfaces.model.ITerraformEngineTemplateInfo;
import team.syndicate.terraform.engine.management.interfaces.service.ITerraformEngineTemplateInfoService;
import team.syndicate.terraform.engine.management.model.internal.WebHookAction;
import team.syndicate.terraform.engine.management.webhook.IWebhookStorageManagerProvider;
import team.syndicate.terraform.engine.management.webhook.SupportsTerraformWebhook;
import team.syndicate.terraform.engine.management.webhook.processor.ITerraformWebhookProcessor;
import team.syndicate.terraform.engine.management.webhook.processor.ITerraformWebhookProcessorProvider;
import team.syndicate.terraform.engine.terraform.integration.model.TerraformTemplateStorageType;
import team.syndicate.terraform.engine.utils.CollectionUtils;

import java.util.Collection;

@Component
public class TerraformTemplateQueuedTaskScheduler {

    private static final Logger LOG = LoggerFactory.getLogger(TerraformTemplateQueuedTaskScheduler.class);

    private final ITerraformEngineTemplateInfoService templateInfoManager;
    private final IWebhookStorageManagerProvider storageManagerProvider;
    private final ITerraformWebhookProcessorProvider webhookProcessorProvider;

    @Autowired
    public TerraformTemplateQueuedTaskScheduler(ITerraformEngineTemplateInfoService templateInfoManager,
                                                IWebhookStorageManagerProvider storageManagerProvider,
                                                ITerraformWebhookProcessorProvider webhookProcessorProvider) {
        this.templateInfoManager = templateInfoManager;
        this.storageManagerProvider = storageManagerProvider;
        this.webhookProcessorProvider = webhookProcessorProvider;
    }

    @Scheduled(cron = "${terraform.queued.task.processing.cron}")
    public void processQueuedTasks() {
        final Collection<ITerraformEngineTemplateInfo> templatesWithQueuedTasks = templateInfoManager.findTemplatesWithQueuedTasks();
        if (CollectionUtils.isEmpty(templatesWithQueuedTasks)) {
            return;
        }

        templatesWithQueuedTasks.forEach(this::processQueuedTaskQuietly);
    }

    private void processQueuedTaskQuietly(final ITerraformEngineTemplateInfo template) {
        try {
            LOG.info("Processing queued task for template {}", template.getTemplateId());
            processQueuedTask(template);
        } catch (Exception e) {
            LOG.error("Failed to process queued task for template {}. Reason: {}", template.getTemplateId(), e.getMessage());
        }
    }

    private void processQueuedTask(final ITerraformEngineTemplateInfo template) {
        final TerraformTemplateStorageType storageType = template.getStorageInfo().getStorageType();
        final SupportsTerraformWebhook storageManager = storageManagerProvider.provideWebhookStorageManager(storageType);
        final String taskName = templateInfoManager.pollQueuedTask(template);
        final WebHookAction action = WebHookAction.fromValue(taskName);
        final ITerraformWebhookProcessor webhookProcessor = webhookProcessorProvider.provide(action);
        webhookProcessor.handleWebhookAction(storageManager, template);
    }
}

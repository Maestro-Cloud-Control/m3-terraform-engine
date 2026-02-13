package team.syndicate.terraform.engine.management.rabbit.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import team.syndicate.terraform.engine.management.interfaces.service.ITerraformEngineTemplateInfoService;
import team.syndicate.terraform.engine.terraform.executor.task.ITerraformTaskExecutor;
import team.syndicate.terraform.engine.terraform.executor.task.provider.TerraformTaskExecutorProvider;
import team.syndicate.terraform.engine.terraform.integration.task.ExecuteTerraformTaskRequest;
import team.syndicate.terraform.engine.utils.JsonUtils;
import team.syndicate.terraform.engine.utils.StringUtils;

import java.util.Optional;

@Component("rabbitTerraformMessageReceiver")
public class RabbitMqTerraformMessageReceiver {

    private static final Logger LOG = LoggerFactory.getLogger(RabbitMqTerraformMessageReceiver.class);

    private final ITerraformEngineTemplateInfoService templateInfoManager;
    private final TerraformTaskExecutorProvider executorProvider;
    private final RabbitTemplate rabbitTemplate;

    @Autowired
    public RabbitMqTerraformMessageReceiver(ITerraformEngineTemplateInfoService templateInfoManager,
                                            TerraformTaskExecutorProvider executorProvider,
                                            RabbitTemplate rabbitTemplate) {
        this.templateInfoManager = templateInfoManager;
        this.executorProvider = executorProvider;
        this.rabbitTemplate = rabbitTemplate;
    }

    @RabbitListener(
            id = "terraform-task",
            queues = "${rabbitmq.terraform.queue}",
            containerFactory = "tfListenerContainer",
            group = "${rabbitmq.terraform.listener.group}"
    )
    public void receiveTerraformTask(String messagePayload, Message message) {
        ExecuteTerraformTaskRequest terraformTaskRequest = JsonUtils.parseJson(messagePayload, ExecuteTerraformTaskRequest.class);
        String task = terraformTaskRequest.getTask();
        ITerraformTaskExecutor<?> executor = executorProvider.provideExecutor(task);
        if (executor == null) {
            LOG.error("Executor for task {} not found", task);
            return;
        }

        String templateId = terraformTaskRequest.getTemplateId();
        MDC.put("task", task);
        MDC.put("templateId", templateId);
        Optional.ofNullable(terraformTaskRequest.getStackId()).ifPresent(stackId -> MDC.put("stackId", stackId));
        String replyQueue = message.getMessageProperties().getReplyTo();
        try {
            Object executionResult = executor.executeTask(terraformTaskRequest);
            if (StringUtils.isNotBlank(replyQueue)) {
                rabbitTemplate.convertAndSend(replyQueue, JsonUtils.convertToJson(executionResult), messagePostProcessor -> {
                    messagePostProcessor.getMessageProperties().setCorrelationId(message.getMessageProperties().getCorrelationId());
                    return messagePostProcessor;
                });
            }
        } catch (Exception e) {
            LOG.error("An error occurred during terraform task execution: {}", e.getMessage());
        } finally {
            templateInfoManager.removeTask(templateId, terraformTaskRequest.getId());
            MDC.clear();
        }
    }
}

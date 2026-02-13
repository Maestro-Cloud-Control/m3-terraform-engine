package team.syndicate.terraform.engine.management.rabbit.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import team.syndicate.terraform.engine.management.interfaces.model.RabbitMqTerraformMessageSenderContext;
import team.syndicate.terraform.engine.management.rabbit.IRabbitMqTerraformMessageSender;
import team.syndicate.terraform.engine.terraform.integration.task.ExecuteTerraformTaskRequest;
import team.syndicate.terraform.engine.terraform.util.JsonUtils;

@Component
public class RabbitMqTerraformMessageSender implements IRabbitMqTerraformMessageSender {

    private final RabbitTemplate rabbitTemplate;
    private final String defaultTerraformExchange;
    private final String defaultTerraformQueue;

    @Autowired
    public RabbitMqTerraformMessageSender(RabbitTemplate rabbitTemplate,
                                          @Value("${rabbitmq.terraform.exchange}") String defaultTerraformExchange,
                                          @Value("${rabbitmq.terraform.queue}") String defaultTerraformQueue) {
        this.rabbitTemplate = rabbitTemplate;
        this.defaultTerraformExchange = defaultTerraformExchange;
        this.defaultTerraformQueue = defaultTerraformQueue;
    }

    @Override
    public void send(RabbitMqTerraformMessageSenderContext context, ExecuteTerraformTaskRequest terraformTaskRequest) {
        String taskMessage = JsonUtils.convertToJson(terraformTaskRequest);
        if (context == null) {
            rabbitTemplate.convertAndSend(defaultTerraformExchange, defaultTerraformQueue, taskMessage);
        } else {
            rabbitTemplate.convertAndSend(context.getExchangeName(), context.getQueueName(), taskMessage);
        }
    }

    @Override
    public <T> T sendAndReceive(RabbitMqTerraformMessageSenderContext context,
                                ExecuteTerraformTaskRequest terraformTaskRequest,
                                TypeReference<T> responseClass) {
        String taskMessage = JsonUtils.convertToJson(terraformTaskRequest);
        final Object response;
        if (context == null) {
            response = rabbitTemplate.convertSendAndReceive(defaultTerraformExchange, defaultTerraformQueue, taskMessage);
        } else {
            response = rabbitTemplate.convertSendAndReceive(context.getExchangeName(), context.getQueueName(), taskMessage);
        }
        return JsonUtils.parseJson((String) response, responseClass);
    }
}

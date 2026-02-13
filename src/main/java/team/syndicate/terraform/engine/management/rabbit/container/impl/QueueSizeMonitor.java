package team.syndicate.terraform.engine.management.rabbit.container.impl;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import team.syndicate.terraform.engine.management.rabbit.container.IConsumerScalingService;
import team.syndicate.terraform.engine.management.rabbit.container.IQueueSizeMonitor;

@Service
public class QueueSizeMonitor implements IQueueSizeMonitor {

    private final RabbitTemplate rabbitTemplate;
    private final IConsumerScalingService consumerScalingService;
    private final String queueName;

    @Autowired
    public QueueSizeMonitor(RabbitTemplate rabbitTemplate,
                            IConsumerScalingService consumerScalingService,
                            @Value("${rabbitmq.terraform.queue}") String queueName) {
        this.rabbitTemplate = rabbitTemplate;
        this.consumerScalingService = consumerScalingService;
        this.queueName = queueName;
    }

    @Scheduled(fixedRateString = "${rabbitmq.listener.scaleCheckInterval:5000}")
    @Override
    public void monitorQueueSize() {
        int queueSize = getQueueSize();
        consumerScalingService.evaluateAndScale(queueSize);
    }

    private int getQueueSize() {
        return rabbitTemplate.execute(channel -> (int) channel.messageCount(queueName));
    }
}

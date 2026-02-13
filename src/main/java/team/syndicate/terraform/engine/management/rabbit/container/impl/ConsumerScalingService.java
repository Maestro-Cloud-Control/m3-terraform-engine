package team.syndicate.terraform.engine.management.rabbit.container.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.listener.MessageListenerContainer;
import org.springframework.amqp.rabbit.listener.RabbitListenerEndpointRegistry;
import org.springframework.amqp.rabbit.listener.SimpleMessageListenerContainer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationListener;
import org.springframework.context.annotation.DependsOn;
import org.springframework.context.event.ContextRefreshedEvent;
import org.springframework.stereotype.Service;
import team.syndicate.terraform.engine.management.rabbit.container.IConsumerScalingService;

@Service
@DependsOn("rabbitTerraformMessageReceiver")
public class ConsumerScalingService implements IConsumerScalingService, ApplicationListener<ContextRefreshedEvent> {

    private static final Logger LOG = LoggerFactory.getLogger(ConsumerScalingService.class);

    private final RabbitListenerEndpointRegistry listenerEndpointRegistry;
    private final RabbitListenerConfiguration listenerConfiguration;
    private SimpleMessageListenerContainer listenerContainer;

    @Autowired
    public ConsumerScalingService(RabbitListenerEndpointRegistry listenerEndpointRegistry,
                                  RabbitListenerConfiguration rabbitListenerConfiguration) {
        this.listenerEndpointRegistry = listenerEndpointRegistry;
        this.listenerConfiguration = rabbitListenerConfiguration;
    }

    @Override
    public void evaluateAndScale(int queueSize) {
        if (listenerContainer == null) {
            LOG.debug("Scaling service is not ready yet");
            return;
        }

        final int activeConsumers = listenerContainer.getActiveConsumerCount();
        final int desiredConsumers = listenerConfiguration.calculateDesiredConsumers(queueSize);
        LOG.debug("Queue size: {}, active consumers: {}, desired consumers: {}",
                queueSize, activeConsumers, desiredConsumers);

        if (desiredConsumers == activeConsumers || desiredConsumers == listenerConfiguration.getLastRequestedConcurrency()) {
            return;
        }

        listenerContainer.setConcurrentConsumers(desiredConsumers);
        listenerConfiguration.setLastRequestedConcurrency(desiredConsumers);
        LOG.debug("Requesting scale consumers to: {}", desiredConsumers);
    }

    @Override
    public void onApplicationEvent(final ContextRefreshedEvent event) {
        final MessageListenerContainer messageListenerContainer = listenerEndpointRegistry.getListenerContainer("terraform-task");
        if (messageListenerContainer instanceof SimpleMessageListenerContainer simpleMessageListenerContainer) {
            this.listenerContainer = simpleMessageListenerContainer;
        } else {
            throw new IllegalArgumentException("Unsupported container type. Expected a SimpleMessageListenerContainer, got: "
                    + messageListenerContainer.getClass().getName());
        }
    }
}

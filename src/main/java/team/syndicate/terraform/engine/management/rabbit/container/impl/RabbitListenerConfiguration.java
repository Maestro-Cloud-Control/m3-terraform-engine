package team.syndicate.terraform.engine.management.rabbit.container.impl;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class RabbitListenerConfiguration {

    private final int minConsumers;
    private final int maxConsumers;
    private final int queueThreshold;

    private int lastRequestedConcurrency;

    public RabbitListenerConfiguration(@Value("${terraform.rabbit.concurrent.consumers.min:1}") int minConcurrentConsumers,
                                       @Value("${terraform.rabbit.concurrent.consumers.max:10}") int maxConcurrentConsumers,
                                       @Value("${terraform.rabbit.queue.threshold:2}") int queueThreshold) {
        this.minConsumers = minConcurrentConsumers;
        this.maxConsumers = maxConcurrentConsumers;
        this.queueThreshold = queueThreshold;
        this.lastRequestedConcurrency = minConcurrentConsumers;
    }

    public int getMinConsumers() {
        return minConsumers;
    }

    public int getMaxConsumers() {
        return maxConsumers;
    }

    public int getQueueThreshold() {
        return queueThreshold;
    }

    public int getLastRequestedConcurrency() {
        return lastRequestedConcurrency;
    }

    public void setLastRequestedConcurrency(int lastRequestedConcurrency) {
        this.lastRequestedConcurrency = lastRequestedConcurrency;
    }

    /**
     * Dynamically calculate the desired consumers:
     * - Calculate based on queue size and threshold
     * - Clamp between minimum consumers, maximum consumers
     *
     * @param queueSize Current queue size
     * @return the adjusted desired number of consumers
     */
    public int calculateDesiredConsumers(int queueSize) {
        // Calculate the ideal number of consumers based on queue size and messagesPerConsumerThreshold
        int desiredConsumers = (int) Math.ceil((double) queueSize / queueThreshold);

        // Clamp the result between min and max consumers
        return Math.clamp(desiredConsumers, minConsumers, maxConsumers);
    }
}

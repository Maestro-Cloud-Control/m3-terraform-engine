package team.syndicate.terraform.engine.management.rabbit.container;

import org.springframework.scheduling.annotation.Scheduled;

public interface IQueueSizeMonitor {
    @Scheduled(fixedRateString = "${rabbitmq.listener.scaleCheckInterval:5000}")
    void monitorQueueSize();
}

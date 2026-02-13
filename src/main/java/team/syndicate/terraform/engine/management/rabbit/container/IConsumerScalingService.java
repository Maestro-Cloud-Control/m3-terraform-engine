package team.syndicate.terraform.engine.management.rabbit.container;

public interface IConsumerScalingService {
    void evaluateAndScale(int queueSize);
}

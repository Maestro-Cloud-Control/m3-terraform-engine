package team.syndicate.terraform.engine.management.interfaces.model;

public class RabbitMqTerraformMessageSenderContext {

    private final String exchangeName;
    private final String queueName;

    public RabbitMqTerraformMessageSenderContext(String exchangeName, String queueName) {
        this.exchangeName = exchangeName;
        this.queueName = queueName;
    }

    public String getExchangeName() {
        return exchangeName;
    }

    public String getQueueName() {
        return queueName;
    }
}

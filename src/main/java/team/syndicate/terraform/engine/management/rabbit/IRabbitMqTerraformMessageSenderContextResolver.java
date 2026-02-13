package team.syndicate.terraform.engine.management.rabbit;

import team.syndicate.terraform.engine.management.interfaces.model.RabbitMqTerraformMessageSenderContext;

import java.util.Map;
import java.util.Optional;

@FunctionalInterface
public interface IRabbitMqTerraformMessageSenderContextResolver {

    Optional<RabbitMqTerraformMessageSenderContext> resolve(Map<String, Object> metadata);
}

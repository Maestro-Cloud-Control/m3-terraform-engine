package team.syndicate.terraform.engine.management.rabbit;

import com.fasterxml.jackson.core.type.TypeReference;
import team.syndicate.terraform.engine.management.interfaces.model.RabbitMqTerraformMessageSenderContext;
import team.syndicate.terraform.engine.terraform.integration.task.ExecuteTerraformTaskRequest;

public interface IRabbitMqTerraformMessageSender {

    void send(RabbitMqTerraformMessageSenderContext context, ExecuteTerraformTaskRequest terraformTaskRequest);

    <T> T sendAndReceive(RabbitMqTerraformMessageSenderContext context,
                         ExecuteTerraformTaskRequest terraformTaskRequest,
                         TypeReference<T> responseClass);
}

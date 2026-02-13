package team.syndicate.terraform.engine.terraform.executor.task;

import team.syndicate.terraform.engine.terraform.integration.task.ExecuteTerraformTaskRequest;

public interface ITerraformTaskExecutor<R> {
    R executeTask(ExecuteTerraformTaskRequest taskRequest);
}

package team.syndicate.terraform.engine.management.interfaces.service;

import team.syndicate.terraform.engine.terraform.executor.task.ITerraformTaskExecutor;

public interface ITerraformEngineTaskExecutor<R> extends ITerraformTaskExecutor<R> {

    String getTask();
}

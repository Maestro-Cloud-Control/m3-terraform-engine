package team.syndicate.terraform.engine.management.interfaces.model;

import team.syndicate.terraform.engine.terraform.integration.model.ITerraformTemplateInfo;
import team.syndicate.terraform.engine.terraform.integration.task.TerraformTask;

import java.util.Map;
import java.util.Queue;

public interface ITerraformEngineTemplateInfo extends ITerraformTemplateInfo {

    Map<String, TerraformTask> getTasksInProgress();

    Queue<String> getAutoTaskQueue();

    String buildLockIdentifier();

    Map<String, Object> getMetadata();
}

package team.syndicate.terraform.engine.management.model;

import team.syndicate.terraform.engine.terraform.integration.task.TerraformTask;

public class TerraformTemplateInProgressTask {

    private final String taskId;
    private final TerraformTask task;

    public TerraformTemplateInProgressTask(String taskId, TerraformTask task) {
        this.taskId = taskId;
        this.task = task;
    }

    public String getTaskId() {
        return taskId;
    }

    public TerraformTask getTask() {
        return task;
    }
}

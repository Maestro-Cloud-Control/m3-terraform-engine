package team.syndicate.terraform.engine.management.model;

import team.syndicate.terraform.engine.terraform.integration.model.TerraformTemplateStorageInfo;
import team.syndicate.terraform.engine.terraform.integration.model.TerraformTemplateUpdateContext;

public class TerraformEngineTemplateUpdateContext extends TerraformTemplateUpdateContext {

    private UpdateParameter<TerraformTemplateInProgressTask> newTask;
    private UpdateParameter<String> newAutoTask;
    private UpdateParameter<TerraformTemplateStorageInfo> newStorageInfo;

    public UpdateParameter<TerraformTemplateInProgressTask> getNewTask() {
        return newTask;
    }

    public TerraformEngineTemplateUpdateContext withNewTask(final TerraformTemplateInProgressTask newTask) {
        this.newTask = new UpdateParameter<>(newTask);
        return this;
    }

    public UpdateParameter<String> getNewAutoTask() {
        return newAutoTask;
    }

    public TerraformEngineTemplateUpdateContext withNewAutoTask(String newAutoTask) {
        this.newAutoTask = new UpdateParameter<>(newAutoTask);
        return this;
    }

    public UpdateParameter<TerraformTemplateStorageInfo> getNewStorageInfo() {
        return newStorageInfo;
    }

    public TerraformEngineTemplateUpdateContext withNewStorageInfo(TerraformTemplateStorageInfo newStorageInfo) {
        this.newStorageInfo = new UpdateParameter<>(newStorageInfo);
        return this;
    }
}

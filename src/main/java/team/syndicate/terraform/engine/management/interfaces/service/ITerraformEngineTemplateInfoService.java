package team.syndicate.terraform.engine.management.interfaces.service;

import team.syndicate.terraform.engine.management.interfaces.model.ITerraformEngineTemplateInfo;
import team.syndicate.terraform.engine.management.model.TerraformTemplateCreationData;
import team.syndicate.terraform.engine.terraform.integration.manager.ITerraformTemplateInfoManager;

import java.util.Collection;
import java.util.Optional;

public interface ITerraformEngineTemplateInfoService extends ITerraformTemplateInfoManager {

    ITerraformEngineTemplateInfo create(TerraformTemplateCreationData data);

    Optional<ITerraformEngineTemplateInfo> find(String templateId);

    void removeTask(String templateId, String taskId);

    Collection<ITerraformEngineTemplateInfo> findTemplatesWithQueuedTasks();

    String pollQueuedTask(ITerraformEngineTemplateInfo template);

    void delete(String templateId);
}

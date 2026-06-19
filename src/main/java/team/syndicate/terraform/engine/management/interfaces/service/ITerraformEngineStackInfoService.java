package team.syndicate.terraform.engine.management.interfaces.service;

import team.syndicate.terraform.engine.terraform.integration.manager.ITerraformStackInfoManager;
import team.syndicate.terraform.engine.terraform.integration.model.ITerraformStackInfo;

import java.util.Collection;
import java.util.Optional;

public interface ITerraformEngineStackInfoService extends ITerraformStackInfoManager {

    Collection<ITerraformStackInfo> findByTemplateName(String tenantName, String templateName);

    Optional<ITerraformStackInfo> findByTemplateName(String tenantName, String templateName, String stackId);

    Collection<ITerraformStackInfo> findByTemplateId(String templateId);
}

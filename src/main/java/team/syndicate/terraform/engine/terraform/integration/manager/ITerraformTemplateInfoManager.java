package team.syndicate.terraform.engine.terraform.integration.manager;

import team.syndicate.terraform.engine.terraform.integration.IContextExtension;
import team.syndicate.terraform.engine.terraform.integration.model.ITerraformTemplateInfo;
import team.syndicate.terraform.engine.terraform.integration.model.TerraformTemplateUpdateContext;

import java.util.Optional;

public interface ITerraformTemplateInfoManager {

    Optional<ITerraformTemplateInfo> getTemplateInfo(String tenantName, String templateName, IContextExtension contextExtension);

    void updateTemplate(ITerraformTemplateInfo template, TerraformTemplateUpdateContext updateContext);

}

package team.syndicate.terraform.engine.management.paas;

import team.syndicate.terraform.engine.management.interfaces.model.ITenantInfo;
import team.syndicate.terraform.engine.management.interfaces.model.ITerraformEngineTemplateInfo;
import team.syndicate.terraform.engine.terraform.integration.IContextExtension;
import team.syndicate.terraform.engine.terraform.integration.model.ITerraformStackInfo;
import team.syndicate.terraform.engine.terraform.integration.model.TerraformUserVariable;

import java.util.Map;

public interface IPlatformServiceTerraformTemplateStorageManager {

    void copyTemplateAsPaasBase(ITerraformEngineTemplateInfo terraformTemplate, String serviceName);

    void applyPaasTemplate(ITenantInfo tenantInfo,
                           ITerraformEngineTemplateInfo template,
                           String requester,
                           Map<String, TerraformUserVariable> userVariables,
                           IContextExtension contextExtension);

    void destroyPaasTemplateStack(ITenantInfo tenantInfo,
                                  ITerraformEngineTemplateInfo template,
                                  ITerraformStackInfo stack, String requester,
                                  IContextExtension contextExtension);

    void deletePaasTemplateBase(ITerraformEngineTemplateInfo terraformTemplate, String serviceName);
}

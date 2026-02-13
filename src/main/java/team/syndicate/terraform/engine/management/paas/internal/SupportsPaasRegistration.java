package team.syndicate.terraform.engine.management.paas.internal;

import team.syndicate.terraform.engine.management.IStorageManager;
import team.syndicate.terraform.engine.terraform.integration.model.ITerraformTemplateInfo;

public interface SupportsPaasRegistration extends IStorageManager {
    void copyTemplateAsPaasBase(ITerraformTemplateInfo terraformTemplate, String serviceName);

    void deletePaasTemplateBase(ITerraformTemplateInfo terraformTemplate, String serviceName);
}

package team.syndicate.terraform.engine.management.paas;

import team.syndicate.terraform.engine.terraform.integration.model.ITerraformTemplateInfo;

import java.util.Map;

public interface IPlatformServiceSensitiveVariableManager {
    void copySecrets(ITerraformTemplateInfo originalTemplate, String paasBaseTemplateId);

    void deleteSecrets(ITerraformTemplateInfo paasBaseTemplate);

    Map<String, Object> getTemplateSecrets(ITerraformTemplateInfo paasBaseTemplate);

    Map<String, Object> getPredefinedSecrets(ITerraformTemplateInfo paasBaseTemplate);
}

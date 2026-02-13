package team.syndicate.terraform.engine.terraform.integration.manager;

import team.syndicate.terraform.engine.terraform.integration.model.ITerraformStackInfo;
import team.syndicate.terraform.engine.terraform.integration.model.ITerraformTemplateInfo;

import java.util.Map;

public interface ITerraformSensitiveVariableManager {

    void saveTemplateSecrets(ITerraformTemplateInfo templateInfo, Map<String, Object> secrets);

    void savePredefinedSecrets(ITerraformTemplateInfo templateInfo, Map<String, Object> secrets);

    void saveStackSecrets(ITerraformTemplateInfo templateInfo,
                          ITerraformStackInfo stackInfo,
                          Map<String, Object> secrets);

    Map<String, Object> getPredefinedSecrets(ITerraformTemplateInfo templateInfo);

    Map<String, Object> getStackSecrets(ITerraformTemplateInfo templateInfo, ITerraformStackInfo stackInfo);

    void deleteTemplateSecrets(ITerraformTemplateInfo templateInfo);

    void deletePredefinedSecrets(ITerraformTemplateInfo templateInfo);

    void deleteStackSecrets(ITerraformTemplateInfo templateInfo, ITerraformStackInfo stackInfo);
}

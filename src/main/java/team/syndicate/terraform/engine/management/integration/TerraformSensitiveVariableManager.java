package team.syndicate.terraform.engine.management.integration;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import team.syndicate.terraform.engine.terraform.integration.manager.ITerraformSensitiveVariableManager;
import team.syndicate.terraform.engine.terraform.integration.model.ITerraformStackInfo;
import team.syndicate.terraform.engine.terraform.integration.model.ITerraformTemplateInfo;
import team.syndicate.terraform.engine.vault.ITerraformVariableSecretManager;

import java.util.Map;

@Service
public class TerraformSensitiveVariableManager implements ITerraformSensitiveVariableManager {

    private final ITerraformVariableSecretManager secretManager;

    @Autowired
    public TerraformSensitiveVariableManager(ITerraformVariableSecretManager secretManager) {
        this.secretManager = secretManager;
    }

    @Override
    public void saveTemplateSecrets(final ITerraformTemplateInfo templateInfo, final Map<String, Object> secrets) {
        secretManager.saveTemplateSecrets(templateInfo.getTemplateId(), secrets);
    }

    @Override
    public void savePredefinedSecrets(final ITerraformTemplateInfo templateInfo, final Map<String, Object> secrets) {
        secretManager.savePredefinedSecrets(templateInfo.getTemplateId(), secrets);
    }

    @Override
    public void saveStackSecrets(final ITerraformTemplateInfo templateInfo,
                                 final ITerraformStackInfo stackInfo,
                                 final Map<String, Object> secrets) {
        secretManager.saveStackSecrets(templateInfo.getTemplateId(), stackInfo.getStackId(), secrets);
    }

    @Override
    public Map<String, Object> getPredefinedSecrets(final ITerraformTemplateInfo templateInfo) {
        return secretManager.getPredefinedSecrets(templateInfo.getTemplateId());
    }

    @Override
    public Map<String, Object> getStackSecrets(final ITerraformTemplateInfo templateInfo, final ITerraformStackInfo stackInfo) {
        return secretManager.getStackSecrets(templateInfo.getTemplateId(), stackInfo.getStackId());
    }

    @Override
    public void deleteTemplateSecrets(final ITerraformTemplateInfo templateInfo) {
        secretManager.deleteTemplateSecrets(templateInfo.getTemplateId());
    }

    @Override
    public void deletePredefinedSecrets(final ITerraformTemplateInfo templateInfo) {
        secretManager.deletePredefinedSecrets(templateInfo.getTemplateId());
    }

    @Override
    public void deleteStackSecrets(final ITerraformTemplateInfo templateInfo, final ITerraformStackInfo stackInfo) {
        secretManager.deleteStackSecrets(templateInfo.getTemplateId(), stackInfo.getStackId());
    }
}

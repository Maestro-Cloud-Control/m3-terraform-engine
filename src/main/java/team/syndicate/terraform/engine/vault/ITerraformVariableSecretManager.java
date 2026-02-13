package team.syndicate.terraform.engine.vault;

import java.util.Map;

public interface ITerraformVariableSecretManager {

    int saveTemplateSecrets(String templateId, Map<String, Object> secrets);

    int savePredefinedSecrets(String templateId, Map<String, Object> secrets);

    int saveStackSecrets(String templateId, String stackId, Map<String, Object> secrets);

    Map<String, Object> getTemplateSecrets(String templateId);

    Map<String, Object> getPredefinedSecrets(String templateId);

    Map<String, Object> getStackSecrets(String templateId, String stackId);

    void deleteTemplateSecrets(String templateId);

    void deleteTemplateSecrets(String templateId, int secretVersion);

    void deletePredefinedSecrets(String templateId);

    void deletePredefinedSecrets(String templateId, int secretVersion);

    void deleteStackSecrets(String templateId, String stackId);

    void deleteStackSecrets(String templateId, String stackId, int secretVersion);
}

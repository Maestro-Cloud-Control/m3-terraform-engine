package team.syndicate.terraform.engine.management.paas.impl;

import org.springframework.stereotype.Service;
import team.syndicate.terraform.engine.management.paas.IPlatformServiceSensitiveVariableManager;
import team.syndicate.terraform.engine.terraform.integration.model.ITerraformTemplateInfo;
import team.syndicate.terraform.engine.terraform.integration.model.TerraformTemplateVariable;
import team.syndicate.terraform.engine.terraform.integration.model.TerraformUserVariable;
import team.syndicate.terraform.engine.vault.ITerraformVariableSecretManager;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.Optional;

@Service
public class PlatformServiceSensitiveVariableManager implements IPlatformServiceSensitiveVariableManager {

    private final ITerraformVariableSecretManager terraformVariableSecretManager;

    public PlatformServiceSensitiveVariableManager(ITerraformVariableSecretManager terraformVariableSecretManager) {
        this.terraformVariableSecretManager = terraformVariableSecretManager;
    }

    @Override
    public void copySecrets(final ITerraformTemplateInfo originalTemplate, final String paasBaseTemplateId) {
        final boolean hasSecuredTemplateVariables = hasSecuredTemplateVariables(originalTemplate);
        if (hasSecuredTemplateVariables) {
            final Map<String, Object> templateSecrets = terraformVariableSecretManager
                    .getTemplateSecrets(originalTemplate.getTemplateId());
            terraformVariableSecretManager.saveTemplateSecrets(paasBaseTemplateId, templateSecrets);
        }

        final boolean hasSecuredPredefinedVariables = hasSecuredPredefinedVariables(originalTemplate);
        if (hasSecuredPredefinedVariables) {
            final Map<String, Object> predefinedSecrets = terraformVariableSecretManager
                    .getPredefinedSecrets(originalTemplate.getTemplateId());
            terraformVariableSecretManager.savePredefinedSecrets(paasBaseTemplateId, predefinedSecrets);
        }
    }

    @Override
    public void deleteSecrets(final ITerraformTemplateInfo paasBaseTemplate) {
        if (hasSecuredTemplateVariables(paasBaseTemplate)) {
            terraformVariableSecretManager.deleteTemplateSecrets(paasBaseTemplate.getTemplateId());
        }
        if (hasSecuredPredefinedVariables(paasBaseTemplate)) {
            terraformVariableSecretManager.deletePredefinedSecrets(paasBaseTemplate.getTemplateId());
        }
    }

    @Override
    public Map<String, Object> getTemplateSecrets(final ITerraformTemplateInfo paasBaseTemplate) {
        if (hasSecuredTemplateVariables(paasBaseTemplate)) {
            return terraformVariableSecretManager.getTemplateSecrets(paasBaseTemplate.getTemplateId());
        }
        return Collections.emptyMap();
    }

    @Override
    public Map<String, Object> getPredefinedSecrets(final ITerraformTemplateInfo paasBaseTemplate) {
        if (hasSecuredPredefinedVariables(paasBaseTemplate)) {
            return terraformVariableSecretManager.getPredefinedSecrets(paasBaseTemplate.getTemplateId());
        }
        return Collections.emptyMap();
    }

    private boolean hasSecuredPredefinedVariables(final ITerraformTemplateInfo template) {
        return Optional.ofNullable(template)
                .map(ITerraformTemplateInfo::getUserVariables)
                .map(Map::values)
                .stream()
                .flatMap(Collection::stream)
                .anyMatch(TerraformUserVariable::isSecured);
    }

    private boolean hasSecuredTemplateVariables(final ITerraformTemplateInfo template) {
        return Optional.ofNullable(template)
                .map(ITerraformTemplateInfo::getTemplateVariables)
                .map(Map::values)
                .stream()
                .flatMap(Collection::stream)
                .anyMatch(TerraformTemplateVariable::isSecured);
    }
}

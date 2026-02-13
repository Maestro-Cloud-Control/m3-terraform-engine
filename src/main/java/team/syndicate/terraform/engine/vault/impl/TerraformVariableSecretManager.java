package team.syndicate.terraform.engine.vault.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.vault.core.VaultTemplate;
import org.springframework.vault.core.VaultVersionedKeyValueOperations;
import org.springframework.vault.support.Versioned;
import team.syndicate.terraform.engine.utils.JsonUtils;
import team.syndicate.terraform.engine.vault.ITerraformVariableSecretManager;

import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class TerraformVariableSecretManager implements ITerraformVariableSecretManager {

    private static final String FOLDER = "terraform";

    private final VaultVersionedKeyValueOperations operations;

    @Autowired
    public TerraformVariableSecretManager(@Value("${vault.kv.engine.path}") String secretEnginePath,
                                          VaultTemplate vaultTemplate) {
        this.operations = vaultTemplate.opsForVersionedKeyValue(secretEnginePath);
    }

    @Override
    public int saveTemplateSecrets(final String templateId, final Map<String, Object> secrets) {
        final String path = buildTemplateSecretPath(templateId);
        Map<String, String> jsonMap = convertToJsonValues(secrets);
        return operations.put(path, jsonMap).getVersion().getVersion();
    }

    @Override
    public int savePredefinedSecrets(final String templateId, final Map<String, Object> secrets) {
        final String path = buildPredefinedSecretPath(templateId);
        Map<String, String> jsonMap = convertToJsonValues(secrets);
        return operations.put(path, jsonMap).getVersion().getVersion();
    }

    @Override
    public int saveStackSecrets(final String templateId, final String stackId, final Map<String, Object> secrets) {
        final String path = buildStackSecretPath(templateId, stackId);
        Map<String, String> jsonMap = convertToJsonValues(secrets);
        return operations.put(path, jsonMap).getVersion().getVersion();
    }

    @Override
    public Map<String, Object> getTemplateSecrets(final String templateId) {
        final String path = buildTemplateSecretPath(templateId);
        return getSecrets(path);
    }

    @Override
    public Map<String, Object> getPredefinedSecrets(final String templateId) {
        final String path = buildPredefinedSecretPath(templateId);
        return getSecrets(path);
    }

    @Override
    public Map<String, Object> getStackSecrets(final String templateId, final String stackId) {
        final String path = buildStackSecretPath(templateId, stackId);
        return getSecrets(path);
    }

    private Map<String, Object> getSecrets(final String path) {
        final Versioned<Map> response = operations.get(path, Map.class);
        final Map<String, String> jsonMap = Optional.ofNullable(response)
                .map(Versioned::getData)
                .map(map -> (Map<String, String>) map)
                .orElse(Collections.emptyMap());
        return parseJsonValues(jsonMap);
    }

    @Override
    public void deleteTemplateSecrets(final String templateId) {
        final String path = buildTemplateSecretPath(templateId);
        operations.opsForKeyValueMetadata().delete(path);
    }

    @Override
    public void deleteTemplateSecrets(String templateId, int secretVersion) {
        final String path = buildTemplateSecretPath(templateId);
        operations.destroy(path, Versioned.Version.from(secretVersion));
    }

    @Override
    public void deletePredefinedSecrets(final String templateId) {
        final String path = buildPredefinedSecretPath(templateId);
        operations.opsForKeyValueMetadata().delete(path);
    }

    @Override
    public void deletePredefinedSecrets(String templateId, int secretVersion) {
        final String path = buildPredefinedSecretPath(templateId);
        operations.destroy(path, Versioned.Version.from(secretVersion));
    }

    @Override
    public void deleteStackSecrets(final String templateId, final String stackId) {
        final String path = buildStackSecretPath(templateId, stackId);
        operations.opsForKeyValueMetadata().delete(path);
    }

    @Override
    public void deleteStackSecrets(String templateId, String stackId, int secretVersion) {
        final String path = buildStackSecretPath(templateId, stackId);
        operations.destroy(path, Versioned.Version.from(secretVersion));
    }


    private Map<String, String> convertToJsonValues(final Map<String, Object> secrets) {
        return secrets.entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, entry -> JsonUtils.convertToJson(entry.getValue())));
    }

    private Map<String, Object> parseJsonValues(final Map<String, String> jsonMap) {
        return jsonMap.entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, entry -> JsonUtils.parseJson(entry.getValue(), Object.class)));
    }

    private String buildTemplateSecretPath(final String templateId) {
        return String.join("/", FOLDER, templateId, "template");
    }

    private String buildPredefinedSecretPath(final String templateId) {
        return String.join("/", FOLDER, templateId, "predefined");
    }

    private String buildStackSecretPath(final String templateId, final String stackId) {
        return String.join("/", FOLDER, templateId, "stack", stackId);
    }
}

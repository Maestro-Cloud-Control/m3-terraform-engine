package team.syndicate.terraform.engine.vault.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.vault.core.VaultTemplate;
import org.springframework.vault.core.VaultVersionedKeyValueOperations;
import org.springframework.vault.support.Versioned;
import team.syndicate.terraform.engine.utils.SecurityUtils;
import team.syndicate.terraform.engine.vault.IGitSecretManager;

import java.util.Optional;

@Service
public class GitSecretManager implements IGitSecretManager {

    private final VaultVersionedKeyValueOperations operations;

    @Autowired
    public GitSecretManager(@Value("${vault.kv.engine.path}") String secretEnginePath,
                            VaultTemplate vaultTemplate) {
        this.operations = vaultTemplate.opsForVersionedKeyValue(secretEnginePath);
    }

    @Override
    public int createSecret(final String templateUuid, final char[] secret) {
        GitSecret gitSecret = new GitSecret();
        gitSecret.setToken(secret);
        final String path = buildSecretPath(templateUuid);
        final Versioned.Metadata metadata = operations.put(path, gitSecret);
        SecurityUtils.clearSensitiveData(secret);
        return metadata.getVersion().getVersion();
    }

    @Override
    public Optional<char[]> getSecret(final String templateUuid) {
        final String path = buildSecretPath(templateUuid);
        return Optional.ofNullable(operations.get(path, GitSecret.class))
                .map(Versioned::getData)
                .map(GitSecret::getToken);
    }

    @Override
    public void deleteSecret(final String templateUuid) {
        final String path = buildSecretPath(templateUuid);
        operations.opsForKeyValueMetadata().delete(path);
    }

    @Override
    public void deleteSecretVersion(final String templateUuid, final int secretVersion) {
        final String path = buildSecretPath(templateUuid);
        operations.destroy(path, Versioned.Version.from(secretVersion));
    }

    private String buildSecretPath(final String identifier) {
        return String.join("/", "git", "template", "repository", identifier);
    }

    public static final class GitSecret {
        private char[] token;

        public char[] getToken() {
            return token;
        }

        private void setToken(char[] token) {
            this.token = token;
        }
    }
}

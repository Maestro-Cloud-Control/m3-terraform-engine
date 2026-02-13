package team.syndicate.terraform.engine.vault.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.vault.core.VaultTemplate;
import org.springframework.vault.core.VaultVersionedKeyValueOperations;
import org.springframework.vault.support.Versioned;
import team.syndicate.terraform.engine.utils.HashUtils;
import team.syndicate.terraform.engine.vault.IGitWebhookSecretManager;
import team.syndicate.terraform.engine.vault.tools.RandomGenerator;

import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.util.Objects;
import java.util.Optional;

@Service
public class GitWebhookSecretManager implements IGitWebhookSecretManager {

    private static final String MISSING_SECRET_ERROR_MESSAGE = "Secret for verification not found; identifier: %s";

    private final VaultVersionedKeyValueOperations operations;
    private final RandomGenerator randomGenerator;

    @Autowired
    public GitWebhookSecretManager(@Value("${vault.kv.engine.path}") String secretEnginePath,
                                   VaultTemplate vaultTemplate,
                                   RandomGenerator randomGenerator) {
        this.operations = vaultTemplate.opsForVersionedKeyValue(secretEnginePath);
        this.randomGenerator = randomGenerator;
    }

    @Override
    public String generateAndSaveToken(final String identifier) {
        final String randomToken = randomGenerator.generate(RandomGenerator.Format.HEX);
        final GitWebhookSecret gitWebhookSecret = new GitWebhookSecret();
        gitWebhookSecret.setToken(randomToken);
        final String path = buildSecretPath(identifier);
        operations.put(path, gitWebhookSecret);
        return randomToken;
    }

    @Override
    public boolean verify(final String identifier, final String payload, final String providedHash) throws NoSuchAlgorithmException, InvalidKeyException {
        final String path = buildSecretPath(identifier);
        final GitWebhookSecret gitWebhookSecret = Optional.ofNullable(operations.get(path, GitWebhookSecret.class))
                .map(Versioned::getData)
                .orElseThrow(() -> new IllegalStateException(String.format(MISSING_SECRET_ERROR_MESSAGE, identifier)));
        final String generatedHash = HashUtils.hmacHex(HashUtils.HMAC_SHA256_ALGORITHM, gitWebhookSecret.getToken(), payload);
        return generatedHash.equalsIgnoreCase(providedHash);
    }

    @Override
    public boolean verify(final String identifier, final String providedSecret) {
        final String path = buildSecretPath(identifier);
        final GitWebhookSecret webhookSecret = Optional.ofNullable(operations.get(path, GitWebhookSecret.class))
                .map(Versioned::getData)
                .orElseThrow(() -> new IllegalStateException(String.format(MISSING_SECRET_ERROR_MESSAGE, identifier)));
        return Objects.equals(webhookSecret.token, providedSecret);
    }

    @Override
    public void deleteSecret(final String identifier) {
        final String path = buildSecretPath(identifier);
        operations.opsForKeyValueMetadata().delete(path);
    }

    private String buildSecretPath(final String identifier) {
        return String.join("/", "git", "webhook", identifier);
    }

    public static final class GitWebhookSecret {
        private String token;

        public String getToken() {
            return token;
        }

        private void setToken(String token) {
            this.token = token;
        }
    }
}

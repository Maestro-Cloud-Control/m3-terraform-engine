package team.syndicate.terraform.engine.vault;

import java.util.Optional;

public interface IGitSecretManager {

    int createSecret(String templateUuid, char[] secret);

    Optional<char[]> getSecret(String templateUuid);

    void deleteSecret(String templateUuid);

    void deleteSecretVersion(String templateUuid, int secretVersion);
}

package team.syndicate.terraform.engine.terraform.integration.model;

import team.syndicate.terraform.engine.terraform.util.Utils;

import java.util.Arrays;
import java.util.Optional;

public enum TerraformTemplateStorageType {

    INTERNAL_STORAGE(false, false),
    GITHUB(true, true),
    GITLAB(true, true),
    S3(false, false);

    private final boolean gitBased;
    private final boolean supportWebhook;

    TerraformTemplateStorageType(boolean gitBased, boolean supportWebhook) {
        this.gitBased = gitBased;
        this.supportWebhook = supportWebhook;
    }

    public static Optional<TerraformTemplateStorageType> fromName(String name) {
        if (Utils.isBlank(name)) {
            return Optional.empty();
        }

        return Arrays.stream(values())
                .filter(storageType -> storageType.name().equalsIgnoreCase(name))
                .findFirst();
    }

    public boolean isGitBased() {
        return gitBased;
    }

    public boolean isSupportWebhook() {
        return supportWebhook;
    }
}

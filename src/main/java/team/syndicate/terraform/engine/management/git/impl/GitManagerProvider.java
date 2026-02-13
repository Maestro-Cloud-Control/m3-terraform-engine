package team.syndicate.terraform.engine.management.git.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import team.syndicate.terraform.engine.git.manager.IGitManager;
import team.syndicate.terraform.engine.management.git.IGitManagerProvider;
import team.syndicate.terraform.engine.terraform.integration.model.TerraformTemplateStorageType;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class GitManagerProvider implements IGitManagerProvider {

    private final Map<TerraformTemplateStorageType, IGitManager> gitProviders;

    @Autowired
    public GitManagerProvider(List<IGitManager> gitManagers) {
        gitProviders = gitManagers.stream()
                .filter(manager -> manager.getStorageType().isGitBased())
                .collect(Collectors.toMap(IGitManager::getStorageType, Function.identity()));
    }

    @Override
    public IGitManager provideManager(final TerraformTemplateStorageType storageType) {
        if (!storageType.isGitBased()) {
            throw new IllegalArgumentException(String.format("Storage type %s is not a Git-based storage", storageType));
        }

        return Optional.ofNullable(gitProviders.get(storageType))
                .orElseThrow(() -> new IllegalArgumentException("There is no manager for git provider " + storageType));
    }
}

package team.syndicate.terraform.engine.management.git;

import team.syndicate.terraform.engine.git.manager.IGitManager;
import team.syndicate.terraform.engine.terraform.integration.model.TerraformTemplateStorageType;

@FunctionalInterface
public interface IGitManagerProvider {
    IGitManager provideManager(TerraformTemplateStorageType storageType);
}

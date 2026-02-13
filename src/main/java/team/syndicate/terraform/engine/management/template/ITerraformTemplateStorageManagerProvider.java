package team.syndicate.terraform.engine.management.template;

import team.syndicate.terraform.engine.terraform.integration.model.TerraformTemplateStorageType;

@FunctionalInterface
public interface ITerraformTemplateStorageManagerProvider {
    ITerraformTemplateStorageManager provideStorageManager(TerraformTemplateStorageType storageType);
}

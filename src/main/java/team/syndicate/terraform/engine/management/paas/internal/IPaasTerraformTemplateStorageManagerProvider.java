package team.syndicate.terraform.engine.management.paas.internal;

import team.syndicate.terraform.engine.terraform.integration.model.TerraformTemplateStorageType;

@FunctionalInterface
public interface IPaasTerraformTemplateStorageManagerProvider {

    SupportsPaasRegistration providePaasStorageManager(TerraformTemplateStorageType storageType);
}

package team.syndicate.terraform.engine.management;

import team.syndicate.terraform.engine.terraform.integration.model.TerraformTemplateStorageType;

import java.util.Collection;

public interface IStorageManager {

    Collection<TerraformTemplateStorageType> getSupportedStorageTypes();
}

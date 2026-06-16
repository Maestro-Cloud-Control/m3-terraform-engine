package team.syndicate.terraform.engine.management.template;

import team.syndicate.terraform.engine.terraform.integration.model.TerraformTemplateStorageInfo;

import java.util.Map;

public interface SupportCreateSystemTemplateCopy {

    TerraformTemplateStorageInfo createSystemInternalCopy(String basePath,
                                                          String templateName,
                                                          Map<String, Object> storageInfo);

    TerraformTemplateStorageInfo updateSystemInternalCopy(String basePath,
                                                          String templateName,
                                                          Map<String, Object> storageInfo);
}

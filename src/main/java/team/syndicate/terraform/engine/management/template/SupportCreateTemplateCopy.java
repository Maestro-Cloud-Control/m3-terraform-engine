package team.syndicate.terraform.engine.management.template;

import team.syndicate.terraform.engine.terraform.integration.model.TerraformTemplateStorageInfo;

import java.util.Map;

public interface SupportCreateTemplateCopy extends ITerraformTemplateStorageManager {

    TerraformTemplateStorageInfo createInternalCopy(String tenantName,
                                                    String templateName,
                                                    Map<String, Object> storageInfo);

    TerraformTemplateStorageInfo updateInternalCopy(String tenantName,
                                                    String templateName,
                                                    Map<String, Object> storageInfo);
}

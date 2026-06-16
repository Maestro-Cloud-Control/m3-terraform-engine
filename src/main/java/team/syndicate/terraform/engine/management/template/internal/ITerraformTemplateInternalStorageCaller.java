package team.syndicate.terraform.engine.management.template.internal;

import team.syndicate.terraform.engine.terraform.integration.TerraformPipeLineContext;
import team.syndicate.terraform.engine.terraform.integration.model.ITerraformTemplateInfo;

import java.io.File;
import java.io.InputStream;

public interface ITerraformTemplateInternalStorageCaller {

    void uploadTemplate(ITerraformTemplateInfo terraformTemplate, String templateContent);

    void uploadFile(String tenantName,
                    String templateName,
                    String fileName,
                    InputStream inputStream,
                    long size);

    void uploadSystemFile(String customPath,
                          String templateName,
                          String fileName,
                          InputStream inputStream,
                          long size);

    void updateTemplate(ITerraformTemplateInfo terraformTemplate, String newContent);

    void copyTemplate(ITerraformTemplateInfo terraformTemplate, String destinationPath);

    void copyExecutionFiles(ITerraformTemplateInfo terraformTemplate, String destinationPath);

    void deleteTemplate(ITerraformTemplateInfo terraformTemplate);

    void deleteTemplateBase(String tenantName, String templateName);

    void deleteSystemTemplateBase(String basePath, String templateName);

    void deletePaasTemplateBase(ITerraformTemplateInfo terraformTemplate, String serviceName);

    void downloadTemplate(TerraformPipeLineContext context, File executionDirectory);

    void downloadStackTemplateCopy(TerraformPipeLineContext context, File targetDirectory);

    void uploadDirectory(String destinationPath, File sourceDirectory);
}

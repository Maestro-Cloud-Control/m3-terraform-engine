package team.syndicate.terraform.engine.management.template.internal.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import team.syndicate.terraform.engine.management.template.internal.ITerraformTemplateInternalStorageCaller;
import team.syndicate.terraform.engine.management.util.TerraformInternalStoragePathUtils;
import team.syndicate.terraform.engine.s3.ITerraformEngineS3FileManager;
import team.syndicate.terraform.engine.terraform.integration.TerraformPipeLineContext;
import team.syndicate.terraform.engine.terraform.integration.model.ITerraformTemplateInfo;

import java.io.File;
import java.io.InputStream;

@Service
public class TerraformTemplateInternalStorageCaller implements ITerraformTemplateInternalStorageCaller {

    private final ITerraformEngineS3FileManager fileManager;
    private final String terraformBucketName;

    @Autowired
    public TerraformTemplateInternalStorageCaller(ITerraformEngineS3FileManager fileManager,
                                                  @Value("${terraform.template.bucket}") String terraformBucketName) {
        this.fileManager = fileManager;
        this.terraformBucketName = terraformBucketName;
    }

    @Override
    public void uploadTemplate(final ITerraformTemplateInfo terraformTemplate,
                               final String templateContent) {
        final String path = TerraformInternalStoragePathUtils.getBaseTemplateFilePath(terraformTemplate);
        fileManager.uploadFile(terraformBucketName, path, templateContent);
    }

    @Override
    public void uploadFile(final String tenantName,
                           final String templateName,
                           final String fileName,
                           final InputStream inputStream,
                           final long size) {
        final String path = TerraformInternalStoragePathUtils.getBaseTemplateFilePath(tenantName, templateName, fileName);
        fileManager.uploadFile(terraformBucketName, path, inputStream, size);
    }

    @Override
    public void uploadSystemFile(final String customPath,
                                 final String templateName,
                                 final String fileName,
                                 final InputStream inputStream,
                                 final long size) {
        final String path = TerraformInternalStoragePathUtils.getCustomBaseTemplateFilePath(customPath, templateName, fileName);
        fileManager.uploadFile(terraformBucketName, path, inputStream, size);
    }

    @Override
    public void updateTemplate(final ITerraformTemplateInfo terraformTemplate, final String newContent) {
        final String path = TerraformInternalStoragePathUtils.getBaseTemplateFilePath(terraformTemplate);
//        final byte[] existingContent = fileManager.getFileContent(terraformBucketName, path);
//        if (Arrays.equals(existingContent, newContent.getBytes())) {
//            throw new UpdateException(UpdateException.Reason.NOTHING_TO_UPDATE);
//        }

        fileManager.uploadFile(terraformBucketName, path, newContent);
    }

    @Override
    public void copyTemplate(final ITerraformTemplateInfo terraformTemplate, final String destinationPath) {
        final String sourcePath = TerraformInternalStoragePathUtils.getBaseTemplateFilePath(terraformTemplate);
        fileManager.copyFile(terraformBucketName, sourcePath, terraformBucketName, destinationPath);
    }

    @Override
    public void copyExecutionFiles(final ITerraformTemplateInfo terraformTemplate, final String destinationPath) {
        final String sourcePath = TerraformInternalStoragePathUtils.getBaseExecutionDirectoryPath(terraformTemplate);
        fileManager.copyDirectoryContent(terraformBucketName, sourcePath, terraformBucketName, destinationPath);
    }

    @Override
    public void deleteTemplate(final ITerraformTemplateInfo terraformTemplate) {
        final String tenantPart = terraformTemplate.isSystem()
                ? TerraformInternalStoragePathUtils.getSystemTemplateBasePath(terraformTemplate)
                : terraformTemplate.getTenantName();
        final String directoryPath = TerraformInternalStoragePathUtils.getRootTemplateDirectoryPath(
                tenantPart, terraformTemplate.getName());
        fileManager.deleteDirectory(terraformBucketName, directoryPath);
    }

    @Override
    public void deleteTemplateBase(final String tenantName, final String templateName) {
        final String baseTemplateDirectoryPath = TerraformInternalStoragePathUtils.getBaseTemplateDirectoryPath(tenantName, templateName);
        fileManager.deleteDirectory(terraformBucketName, baseTemplateDirectoryPath);
    }

    @Override
    public void deleteSystemTemplateBase(final String basePath, final String templateName) {
        final String baseTemplateDirectoryPath = TerraformInternalStoragePathUtils.getCustomBaseTemplateDirectoryPath(basePath, templateName);
        fileManager.deleteDirectory(terraformBucketName, baseTemplateDirectoryPath);
    }

    @Override
    public void deletePaasTemplateBase(final ITerraformTemplateInfo terraformTemplate, final String serviceName) {
        final String paasBaseDirectoryPath = TerraformInternalStoragePathUtils.getPaasBaseDirectoryPath(terraformTemplate, serviceName);
        fileManager.deleteDirectory(terraformBucketName, paasBaseDirectoryPath);
    }

    @Override
    public void downloadTemplate(final TerraformPipeLineContext context, final File targetDirectory) {
        final String directoryPath = TerraformInternalStoragePathUtils.getBaseTemplateDirectoryPath(context);
        fileManager.downloadDirectory(terraformBucketName, directoryPath, targetDirectory);
    }

    @Override
    public void downloadStackTemplateCopy(final TerraformPipeLineContext context, final File targetDirectory) {
        final String directoryPath = TerraformInternalStoragePathUtils.getTemplateDirectoryPath(context);
        fileManager.downloadDirectory(terraformBucketName, directoryPath, targetDirectory);
    }

    @Override
    public void uploadDirectory(final String destinationPath, final File sourceDirectory) {
        fileManager.uploadDirectory(terraformBucketName, destinationPath, sourceDirectory);
    }
}

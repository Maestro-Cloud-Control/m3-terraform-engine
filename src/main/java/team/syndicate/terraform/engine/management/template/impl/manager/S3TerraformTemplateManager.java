package team.syndicate.terraform.engine.management.template.impl.manager;

import com.fasterxml.jackson.core.type.TypeReference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.auth.credentials.AwsCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3AsyncClient;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.ListObjectsV2Request;
import software.amazon.awssdk.services.s3.model.ListObjectsV2Response;
import software.amazon.awssdk.services.s3.model.S3Object;
import software.amazon.awssdk.transfer.s3.S3TransferManager;
import software.amazon.awssdk.transfer.s3.model.DirectoryDownload;
import software.amazon.awssdk.transfer.s3.model.DownloadDirectoryRequest;
import team.syndicate.terraform.engine.management.credentials.ITerraformCredentialsProvider;
import team.syndicate.terraform.engine.management.interfaces.model.ITerraformEngineTemplateInfo;
import team.syndicate.terraform.engine.management.interfaces.model.RabbitMqTerraformMessageSenderContext;
import team.syndicate.terraform.engine.management.interfaces.service.ITerraformEngineStackInfoService;
import team.syndicate.terraform.engine.management.interfaces.service.ITerraformEngineTemplateInfoService;
import team.syndicate.terraform.engine.management.interfaces.service.ITerraformEngineTemplateLockService;
import team.syndicate.terraform.engine.management.model.CreateOrUpdateTerraformTemplateParams;
import team.syndicate.terraform.engine.management.rabbit.IRabbitMqTerraformMessageSender;
import team.syndicate.terraform.engine.management.rabbit.IRabbitMqTerraformMessageSenderContextResolver;
import team.syndicate.terraform.engine.management.template.SupportCreateSystemTemplateCopy;
import team.syndicate.terraform.engine.management.template.SupportCreateTemplateCopy;
import team.syndicate.terraform.engine.management.template.internal.ITerraformTemplateInternalStorageCaller;
import team.syndicate.terraform.engine.terraform.integration.TerraformPipeLineContext;
import team.syndicate.terraform.engine.terraform.integration.model.ITerraformTemplateInfo;
import team.syndicate.terraform.engine.terraform.integration.model.TerraformTemplateStorageInfo;
import team.syndicate.terraform.engine.terraform.integration.model.TerraformTemplateStorageType;
import team.syndicate.terraform.engine.terraform.integration.task.ExecuteTerraformTaskRequest;
import team.syndicate.terraform.engine.utils.StringUtils;
import team.syndicate.terraform.engine.vault.ITerraformVariableSecretManager;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@Service
public class S3TerraformTemplateManager extends AbstractTerraformTemplateManager
        implements SupportCreateTemplateCopy, SupportCreateSystemTemplateCopy {

    private static final Logger LOG = LoggerFactory.getLogger(S3TerraformTemplateManager.class);

    private final ITerraformCredentialsProvider<AwsCredentialsProvider> credentialsProvider;

    @Autowired
    public S3TerraformTemplateManager(ITerraformEngineTemplateInfoService templateInfoManager,
                                      ITerraformEngineStackInfoService stackInfoManager,
                                      ITerraformTemplateInternalStorageCaller internalStorageCaller,
                                      Optional<IRabbitMqTerraformMessageSenderContextResolver> terraformMessageSenderContextResolver,
                                      IRabbitMqTerraformMessageSender terraformMessageSender,
                                      ITerraformVariableSecretManager secretManager,
                                      Optional<ITerraformEngineTemplateLockService> lockService,
                                      Optional<ITerraformCredentialsProvider<AwsCredentialsProvider>> credentialsProvider) {
        super(templateInfoManager, stackInfoManager, internalStorageCaller, terraformMessageSenderContextResolver,
                terraformMessageSender, secretManager, lockService);
        this.credentialsProvider = credentialsProvider.orElse(null);
    }

    @Override
    public Collection<TerraformTemplateStorageType> getSupportedStorageTypes() {
        return Collections.singleton(TerraformTemplateStorageType.S3);
    }

    @Override
    protected void validateParameters(final ITerraformTemplateInfo template,
                                      final CreateOrUpdateTerraformTemplateParams params) {
        // do nothing
    }

    @Override
    protected TerraformTemplateStorageInfo configureStorage(final ITerraformTemplateInfo terraformTemplate,
                                                            final CreateOrUpdateTerraformTemplateParams params) {
        return buildStorageInfo(terraformTemplate, params);
    }

    private TerraformTemplateStorageInfo buildStorageInfo(final ITerraformTemplateInfo terraformTemplate,
                                                          final CreateOrUpdateTerraformTemplateParams params) {
        final CreateOrUpdateTerraformTemplateParams.S3StorageSpecificInfo storageInfo = getStorageInfo(params);
        if (storageInfo.isCreateCopy()) {
            final Map<String, Object> metadata = new HashMap<>(params.getMetadata());
            metadata.put("storageInfo", storageInfo);
            metadata.put("storageType", TerraformTemplateStorageType.S3);
            final ExecuteTerraformTaskRequest request = new ExecuteTerraformTaskRequest()
                    .withCloud(terraformTemplate.getCloud())
                    .withTenantName(terraformTemplate.getTenantName())
                    .withTenantDisplayName(terraformTemplate.getTenantDisplayName())
                    .withTemplateName(terraformTemplate.getName())
                    .withTemplateId(terraformTemplate.getTemplateId())
                    .withRequester("SYSTEM")
                    .withTask("CREATE_COPY")
                    .withMetadata(metadata);
            return sendTaskAndReceiveResult(request, params.getMetadata());
        }
        return new TerraformTemplateStorageInfo().withStorageType(TerraformTemplateStorageType.S3)
                .withStorageParams(Map.of(
                        TerraformTemplateStorageInfo.Fields.BUCKET_NAME, storageInfo.getBucketName(),
                        TerraformTemplateStorageInfo.Fields.PREFIX, storageInfo.getPrefix(),
                        TerraformTemplateStorageInfo.Fields.REGION, storageInfo.getRegion(),
                        TerraformTemplateStorageInfo.Fields.PARENT_ID, storageInfo.getParentId()
                ));
    }

    private TerraformTemplateStorageInfo sendTaskAndReceiveResult(final ExecuteTerraformTaskRequest request,
                                                                  final Map<String, Object> metadata) {
        final RabbitMqTerraformMessageSenderContext senderContext = getSenderContext(metadata);
        return terraformMessageSender.sendAndReceive(senderContext, request, new TypeReference<>() {});
    }

    @Override
    public TerraformTemplateStorageInfo createInternalCopy(final String tenantName,
                                                           final String templateName,
                                                           final Map<String, Object> storageInfo) {
        return createInternalCopyFromS3(templateName, storageInfo,
                (fileName, inputStream, size) ->
                        internalStorageCaller.uploadFile(tenantName, templateName, fileName, inputStream, size),
                "Tenant " + tenantName);
    }

    @Override
    public TerraformTemplateStorageInfo updateInternalCopy(final String tenantName,
                                                           final String templateName,
                                                           final Map<String, Object> storageInfo) {
        internalStorageCaller.deleteTemplateBase(tenantName, templateName);
        LOG.info("Previous internal copy deleted for tenant {}; template {}", tenantName, templateName);
        return createInternalCopy(tenantName, templateName, storageInfo);
    }

    @Override
    public TerraformTemplateStorageInfo createSystemInternalCopy(final String basePath,
                                                                 final String templateName,
                                                                 final Map<String, Object> storageInfo) {
        return createInternalCopyFromS3(templateName, storageInfo,
                (fileName, inputStream, size) ->
                        internalStorageCaller.uploadSystemFile(basePath, templateName, fileName, inputStream, size),
                "System template");
    }

    @Override
    public TerraformTemplateStorageInfo updateSystemInternalCopy(final String basePath,
                                                                 final String templateName,
                                                                 final Map<String, Object> storageInfo) {
        internalStorageCaller.deleteSystemTemplateBase(basePath, templateName);
        LOG.info("Previous internal copy deleted for system template {}", templateName);
        return createSystemInternalCopy(basePath, templateName, storageInfo);
    }

    private TerraformTemplateStorageInfo createInternalCopyFromS3(final String templateName,
                                                                  final Map<String, Object> storageInfo,
                                                                  final UploadFunction uploadFunction,
                                                                  final String logContext) {
        LOG.info("{}; template {}. Creating internal copy", logContext, templateName);
        final long startTime = System.currentTimeMillis();

        try (final S3Client sourceClient = S3Client.builder()
                .region(Region.of((String) storageInfo.get(TerraformTemplateStorageInfo.Fields.REGION)))
                .forcePathStyle(true)
                .credentialsProvider(credentialsProvider.provide((String) storageInfo.get(TerraformTemplateStorageInfo.Fields.PARENT_ID)))
                .build()) {
            final String prefix = (String) storageInfo.get(TerraformTemplateStorageInfo.Fields.PREFIX);
            final ListObjectsV2Request listRequest = ListObjectsV2Request.builder()
                    .bucket((String) storageInfo.get(TerraformTemplateStorageInfo.Fields.BUCKET_NAME))
                    .prefix(prefix)
                    .build();

            final ListObjectsV2Response listResponse = sourceClient.listObjectsV2(listRequest);
            for (final S3Object object : listResponse.contents()) {
                final String key = object.key().substring(prefix.length());
                if (StringUtils.isBlank(key)) {
                    continue;
                }
                streamToInternalStorage(key, sourceClient,
                        (String) storageInfo.get(TerraformTemplateStorageInfo.Fields.BUCKET_NAME),
                        object.key(), object.size(), uploadFunction);
            }
        }

        LOG.info("{}; template {}. Internal copy created in {} ms", logContext, templateName,
                System.currentTimeMillis() - startTime);
        return new TerraformTemplateStorageInfo().withStorageType(TerraformTemplateStorageType.INTERNAL_STORAGE);
    }

    private void streamToInternalStorage(final String fileName,
                                         final S3Client sourceClient,
                                         final String sourceBucket,
                                         final String sourceKey,
                                         final long size,
                                         final UploadFunction uploadFunction) {
        try (final InputStream sourceObjectStream = sourceClient.getObject(GetObjectRequest.builder()
                .bucket(sourceBucket)
                .key(sourceKey)
                .build())) {
            uploadFunction.upload(fileName, sourceObjectStream, size);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to create template copy");
        }
    }

    private CreateOrUpdateTerraformTemplateParams.S3StorageSpecificInfo getStorageInfo(final CreateOrUpdateTerraformTemplateParams params) {
        final CreateOrUpdateTerraformTemplateParams.StorageSpecificInfo storageSpecificInfo = params.getStorageInfo();
        if (storageSpecificInfo instanceof CreateOrUpdateTerraformTemplateParams.S3StorageSpecificInfo s3StorageSpecificInfo) {
            return s3StorageSpecificInfo;
        }
        throw new IllegalArgumentException("Got malformed terraform template params");
    }

    @Override
    protected TerraformTemplateStorageInfo updateStorageContent(final ITerraformEngineTemplateInfo existingTemplate,
                                                                final CreateOrUpdateTerraformTemplateParams params) {
        return buildStorageInfo(existingTemplate, params);
    }

    @Override
    protected void clearStorageContent(final ITerraformTemplateInfo template) {
        internalStorageCaller.deleteTemplate(template);
    }

    @Override
    protected void copyPaasBaseTemplateToInternalStorage(final ITerraformTemplateInfo terraformTemplate,
                                                         final String serviceName) {
        throw new UnsupportedOperationException();
    }

    @Override
    protected File downloadTemplateFromStorage(final TerraformPipeLineContext context, final File targetDirectory) {
        final ITerraformTemplateInfo template = context.getTemplate();
        final TerraformTemplateStorageInfo storageInfo = template.getStorageInfo();
        final Map<String, String> storageParams = storageInfo.getStorageParams();
        DownloadDirectoryRequest request = DownloadDirectoryRequest.builder()
                .bucket(storageParams.get(TerraformTemplateStorageInfo.Fields.BUCKET_NAME))
                .destination(targetDirectory.toPath())
                .listObjectsV2RequestTransformer(transformer -> transformer.prefix(storageParams.get(TerraformTemplateStorageInfo.Fields.PREFIX)))
                .build();
        try (final S3TransferManager transferManager = getTransferManager(storageParams.get(TerraformTemplateStorageInfo.Fields.REGION),
                storageParams.get(TerraformTemplateStorageInfo.Fields.PARENT_ID))) {
            DirectoryDownload directoryDownload = transferManager.downloadDirectory(request);
            directoryDownload.completionFuture().join();
        }
        return targetDirectory;
    }

    private S3TransferManager getTransferManager(final String region, final String parentId) {
        S3AsyncClient asyncClient = S3AsyncClient.builder()
                .region(Region.of(region))
                .forcePathStyle(true)
                .credentialsProvider(credentialsProvider.provide(parentId))
                .build();
        return S3TransferManager.builder()
                .s3Client(asyncClient)
                .build();
    }

    @Override
    protected Logger getLogger() {
        return LOG;
    }

    @FunctionalInterface
    private interface UploadFunction {
        void upload(String fileName, InputStream inputStream, long size) throws IOException;
    }
}

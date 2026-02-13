package team.syndicate.terraform.engine.management.template.impl.manager;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import team.syndicate.terraform.engine.management.interfaces.model.ITerraformEngineTemplateInfo;
import team.syndicate.terraform.engine.management.interfaces.service.ITerraformEngineStackInfoService;
import team.syndicate.terraform.engine.management.interfaces.service.ITerraformEngineTemplateInfoService;
import team.syndicate.terraform.engine.management.interfaces.service.ITerraformEngineTemplateLockService;
import team.syndicate.terraform.engine.management.model.CreateOrUpdateTerraformTemplateParams;
import team.syndicate.terraform.engine.management.rabbit.IRabbitMqTerraformMessageSender;
import team.syndicate.terraform.engine.management.rabbit.IRabbitMqTerraformMessageSenderContextResolver;
import team.syndicate.terraform.engine.management.template.internal.ITerraformTemplateInternalStorageCaller;
import team.syndicate.terraform.engine.management.util.TerraformInternalStoragePathUtils;
import team.syndicate.terraform.engine.terraform.integration.TerraformPipeLineContext;
import team.syndicate.terraform.engine.terraform.integration.model.ITerraformTemplateInfo;
import team.syndicate.terraform.engine.terraform.integration.model.TerraformTemplateStorageInfo;
import team.syndicate.terraform.engine.terraform.integration.model.TerraformTemplateStorageType;
import team.syndicate.terraform.engine.vault.ITerraformVariableSecretManager;

import java.io.File;
import java.util.Collection;
import java.util.Collections;
import java.util.Optional;

@Service
public class InternalTerraformTemplateManager extends AbstractTerraformTemplateManager {

    private static final Logger LOG = LoggerFactory.getLogger(InternalTerraformTemplateManager.class);

    @Autowired
    public InternalTerraformTemplateManager(ITerraformEngineTemplateInfoService templateInfoManager,
                                            ITerraformEngineStackInfoService stackInfoManager,
                                            ITerraformTemplateInternalStorageCaller internalStorageCaller,
                                            Optional<IRabbitMqTerraformMessageSenderContextResolver> terraformMessageSenderResolver,
                                            IRabbitMqTerraformMessageSender terraformMessageSender,
                                            ITerraformVariableSecretManager variableSecretManager,
                                            Optional<ITerraformEngineTemplateLockService> lockService) {
        super(templateInfoManager, stackInfoManager, internalStorageCaller, terraformMessageSenderResolver, terraformMessageSender, variableSecretManager, lockService);
    }

    @Override
    protected void validateParameters(ITerraformTemplateInfo template, CreateOrUpdateTerraformTemplateParams params) {
        // do nothing
    }

    @Override
    protected TerraformTemplateStorageInfo configureStorage(final ITerraformTemplateInfo terraformTemplate,
                                                            final CreateOrUpdateTerraformTemplateParams params) {
        final String tenantName = terraformTemplate.getTenantName();
        final CreateOrUpdateTerraformTemplateParams.InternalStorageSpecificInfo storageSpecificInfo = getStorageSpecificInfo(params);
        if (!storageSpecificInfo.isPreUploaded()) {
            internalStorageCaller.uploadTemplate(terraformTemplate, storageSpecificInfo.getTemplateContent());
            LOG.info("Template {} file for tenant {} was uploaded successfully", terraformTemplate.getName(), tenantName);
        }
        return new TerraformTemplateStorageInfo().withStorageType(TerraformTemplateStorageType.INTERNAL_STORAGE);
    }

    @Override
    protected TerraformTemplateStorageInfo updateStorageContent(final ITerraformEngineTemplateInfo existingTemplate,
                                                                final CreateOrUpdateTerraformTemplateParams params) {
        assertInternalStorageTemplate(existingTemplate);
        final CreateOrUpdateTerraformTemplateParams.InternalStorageSpecificInfo storageSpecificInfo = getStorageSpecificInfo(params);
        if (!storageSpecificInfo.isPreUploaded()) {
            internalStorageCaller.updateTemplate(existingTemplate, storageSpecificInfo.getTemplateContent());
        }
        return existingTemplate.getStorageInfo();
    }

    private void assertInternalStorageTemplate(final ITerraformTemplateInfo existingTemplate) {
        final TerraformTemplateStorageInfo storageInfo = existingTemplate.getStorageInfo();
        final TerraformTemplateStorageType templateStorageType = storageInfo.getStorageType();
        if (TerraformTemplateStorageType.INTERNAL_STORAGE != templateStorageType) {
            throw new IllegalStateException(
                    String.format(CHANGE_STORAGE_TYPE_ERROR_MESSAGE, existingTemplate.getName(), templateStorageType));
        }
    }

    private CreateOrUpdateTerraformTemplateParams.InternalStorageSpecificInfo getStorageSpecificInfo(final CreateOrUpdateTerraformTemplateParams params) {
        final CreateOrUpdateTerraformTemplateParams.StorageSpecificInfo storageSpecificInfo = params.getStorageInfo();
        if (storageSpecificInfo instanceof CreateOrUpdateTerraformTemplateParams.InternalStorageSpecificInfo internalStorageSpecificInfo) {
            return internalStorageSpecificInfo;
        }
        throw new IllegalArgumentException("Got malformed terraform template params");
    }

    @Override
    protected void clearStorageContent(final ITerraformTemplateInfo template) {
        try {
            internalStorageCaller.deleteTemplate(template);
        } catch (Exception e) {
            LOG.error("Failed to delete template {} directory for tenant {}. Reason: {}",
                    template.getName(), template.getTenantName(), e.getMessage(), e);
        }
    }

    @Override
    protected File downloadTemplateFromStorage(final TerraformPipeLineContext context,
                                               final File targetDirectory) {
        internalStorageCaller.downloadTemplate(context, targetDirectory);
        return targetDirectory;
    }

    @Override
    protected Logger getLogger() {
        return LOG;
    }

    @Override
    protected void copyPaasBaseTemplateToInternalStorage(final ITerraformTemplateInfo terraformTemplate,
                                                         final String serviceName) {
        final String destinationPath = TerraformInternalStoragePathUtils.getPaasBaseTemplatePath(terraformTemplate, serviceName);
        internalStorageCaller.copyTemplate(terraformTemplate, destinationPath);
    }

    @Override
    public Collection<TerraformTemplateStorageType> getSupportedStorageTypes() {
        return Collections.singleton(TerraformTemplateStorageType.INTERNAL_STORAGE);
    }
}

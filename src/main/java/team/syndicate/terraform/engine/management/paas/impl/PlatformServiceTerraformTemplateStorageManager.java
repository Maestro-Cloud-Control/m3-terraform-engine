package team.syndicate.terraform.engine.management.paas.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import team.syndicate.terraform.engine.management.interfaces.model.ITenantInfo;
import team.syndicate.terraform.engine.management.interfaces.model.ITerraformEngineTemplateInfo;
import team.syndicate.terraform.engine.management.paas.IPlatformServiceTerraformTemplateStorageManager;
import team.syndicate.terraform.engine.management.paas.internal.IPaasTerraformTemplateStorageManagerProvider;
import team.syndicate.terraform.engine.management.paas.internal.SupportsPaasRegistration;
import team.syndicate.terraform.engine.management.template.ITerraformTemplateStorageManager;
import team.syndicate.terraform.engine.management.template.ITerraformTemplateStorageManagerProvider;
import team.syndicate.terraform.engine.terraform.integration.IContextExtension;
import team.syndicate.terraform.engine.terraform.integration.model.ITerraformStackInfo;
import team.syndicate.terraform.engine.terraform.integration.model.TerraformTemplateStorageType;
import team.syndicate.terraform.engine.terraform.integration.model.TerraformUserVariable;

import java.util.Map;

@Service
public class PlatformServiceTerraformTemplateStorageManager implements IPlatformServiceTerraformTemplateStorageManager {

    private final IPaasTerraformTemplateStorageManagerProvider paasStorageManagerProvider;
    private final ITerraformTemplateStorageManagerProvider templateStorageManagerProvider;

    @Autowired
    public PlatformServiceTerraformTemplateStorageManager(IPaasTerraformTemplateStorageManagerProvider paasStorageManagerProvider,
                                                          ITerraformTemplateStorageManagerProvider templateStorageManagerProvider) {
        this.paasStorageManagerProvider = paasStorageManagerProvider;
        this.templateStorageManagerProvider = templateStorageManagerProvider;
    }

    @Override
    public void copyTemplateAsPaasBase(final ITerraformEngineTemplateInfo terraformTemplate, final String serviceName) {
        final TerraformTemplateStorageType storageType = terraformTemplate.getStorageInfo().getStorageType();
        final SupportsPaasRegistration storageManager = paasStorageManagerProvider.providePaasStorageManager(storageType);
        storageManager.copyTemplateAsPaasBase(terraformTemplate, serviceName);
    }

    @Override
    public void applyPaasTemplate(final ITenantInfo tenantInfo,
                                  final ITerraformEngineTemplateInfo template,
                                  final String requester,
                                  final Map<String, TerraformUserVariable> userVariables,
                                  final IContextExtension contextExtension) {
        final TerraformTemplateStorageType storageType = template.getStorageInfo().getStorageType();
        final ITerraformTemplateStorageManager storageManager = templateStorageManagerProvider.provideStorageManager(storageType);
        storageManager.applyTemplate(tenantInfo, template, null, requester, userVariables, contextExtension);
    }

    @Override
    public void destroyPaasTemplateStack(final ITenantInfo tenantInfo,
                                         final ITerraformEngineTemplateInfo template,
                                         final ITerraformStackInfo stack, final String requester,
                                         final IContextExtension contextExtension) {
        final TerraformTemplateStorageType storageType = template.getStorageInfo().getStorageType();
        final ITerraformTemplateStorageManager storageManager = templateStorageManagerProvider.provideStorageManager(storageType);
        storageManager.destroyTemplateStack(tenantInfo, template, stack, requester, contextExtension);
    }

    @Override
    public void deletePaasTemplateBase(final ITerraformEngineTemplateInfo terraformTemplate, final String serviceName) {
        final TerraformTemplateStorageType storageType = terraformTemplate.getStorageInfo().getStorageType();
        final SupportsPaasRegistration storageManager = paasStorageManagerProvider.providePaasStorageManager(storageType);
        storageManager.deletePaasTemplateBase(terraformTemplate, serviceName);
    }
}

package team.syndicate.terraform.engine.management.template;

import team.syndicate.terraform.engine.management.IStorageManager;
import team.syndicate.terraform.engine.management.interfaces.model.ITenantInfo;
import team.syndicate.terraform.engine.management.interfaces.model.ITerraformEngineTemplateInfo;
import team.syndicate.terraform.engine.management.model.CreateOrUpdateTerraformTemplateParams;
import team.syndicate.terraform.engine.management.model.DeleteTerraformTemplateResult;
import team.syndicate.terraform.engine.management.model.TerraformTemplateLockInfo;
import team.syndicate.terraform.engine.terraform.integration.IContextExtension;
import team.syndicate.terraform.engine.terraform.integration.TerraformPipeLineContext;
import team.syndicate.terraform.engine.terraform.integration.model.ITerraformStackInfo;
import team.syndicate.terraform.engine.terraform.integration.model.TerraformUserVariable;

import java.io.File;
import java.util.Date;
import java.util.Map;

public interface ITerraformTemplateStorageManager extends IStorageManager {

    // Tenant template methods
    ITerraformEngineTemplateInfo createTemplate(ITenantInfo tenant, String owner, CreateOrUpdateTerraformTemplateParams params);

    ITerraformEngineTemplateInfo updateTemplate(ITerraformEngineTemplateInfo existingTemplate,
                                                String requester,
                                                CreateOrUpdateTerraformTemplateParams params);

    // System template methods
    ITerraformEngineTemplateInfo createSystemTemplate(String cloud, CreateOrUpdateTerraformTemplateParams params);

    ITerraformEngineTemplateInfo updateSystemTemplate(ITerraformEngineTemplateInfo existingTemplate,
                                                      CreateOrUpdateTerraformTemplateParams params);

    void planTemplate(ITerraformEngineTemplateInfo template, String requester,
                      Map<String, TerraformUserVariable> requestVariables);

    void applyTemplate(ITerraformEngineTemplateInfo template, String requester,
                       Map<String, TerraformUserVariable> requestVariables);

    void applyTemplate(ITenantInfo tenantInfo,
                       ITerraformEngineTemplateInfo template,
                       String stackId,
                       String requester,
                       Map<String, TerraformUserVariable> requestVariables,
                       IContextExtension contextExtension);

    void destroyTemplateStack(ITerraformEngineTemplateInfo template, String stackId, String requester);

    void destroyTemplateStack(ITenantInfo tenantInfo,
                              ITerraformEngineTemplateInfo template,
                              ITerraformStackInfo stack,
                              String requester,
                              IContextExtension contextExtension);

    DeleteTerraformTemplateResult deleteTemplate(ITerraformEngineTemplateInfo template);

    DeleteTerraformTemplateResult forceDeleteTemplate(ITerraformEngineTemplateInfo template);

    File downloadTemplate(TerraformPipeLineContext context, File executionDirectory);

    boolean lockTemplate(ITerraformEngineTemplateInfo template,
                         String lockDescription,
                         Date expiration,
                         String requester);

    boolean unlockTemplate(ITerraformEngineTemplateInfo template,
                           String lockDescription,
                           String requester);

    boolean prolongTemplateLock(ITerraformEngineTemplateInfo template,
                                String lockDescription,
                                Date expiration,
                                String requester);

    TerraformTemplateLockInfo getTemplateLock(ITerraformEngineTemplateInfo template);
}

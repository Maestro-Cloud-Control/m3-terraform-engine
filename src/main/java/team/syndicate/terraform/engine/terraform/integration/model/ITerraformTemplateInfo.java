package team.syndicate.terraform.engine.terraform.integration.model;

import java.util.Map;
import java.util.Set;

public interface ITerraformTemplateInfo {

    String getTemplateId();

    String getName();

    String getDescription();

    String getTenantName();

    String getTenantDisplayName();

    String getCloud();

    String getOwner();

    boolean isMultiStack();

    TemplateStatus getStatus();

    Set<String> getProviders();

    Map<String, TerraformUserVariable> getUserVariables();

    Map<String, TerraformTemplateVariable> getTemplateVariables();

    TerraformTemplateStorageInfo getStorageInfo();

    String getTemplateFileName();

    boolean isSystem();

    Map<String, Object> getMetadata();
}

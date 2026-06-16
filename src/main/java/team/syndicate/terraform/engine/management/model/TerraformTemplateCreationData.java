package team.syndicate.terraform.engine.management.model;

import team.syndicate.terraform.engine.terraform.integration.model.TemplateFormat;
import team.syndicate.terraform.engine.terraform.integration.model.TemplateStatus;

import java.util.Map;

public class TerraformTemplateCreationData {

    private String templateName;
    private String description;
    private String tenantName;
    private String tenantDisplayName;
    private String cloud;
    private TemplateStatus status;
    private TemplateFormat format;
    private String owner;
    private boolean multiStack;
    private boolean system;
    private Map<String, Object> metadata;

    public String getTemplateName() {
        return templateName;
    }

    public TerraformTemplateCreationData withTemplateName(String templateName) {
        this.templateName = templateName;
        return this;
    }

    public String getDescription() {
        return description;
    }

    public TerraformTemplateCreationData withDescription(String description) {
        this.description = description;
        return this;
    }

    public String getTenantName() {
        return tenantName;
    }

    public TerraformTemplateCreationData withTenantName(String tenantName) {
        this.tenantName = tenantName;
        return this;
    }

    public String getTenantDisplayName() {
        return tenantDisplayName;
    }

    public TerraformTemplateCreationData withTenantDisplayName(String tenantDisplayName) {
        this.tenantDisplayName = tenantDisplayName;
        return this;
    }

    public String getCloud() {
        return cloud;
    }

    public TerraformTemplateCreationData withCloud(String cloud) {
        this.cloud = cloud;
        return this;
    }

    public TemplateStatus getStatus() {
        return status;
    }

    public TerraformTemplateCreationData withStatus(TemplateStatus status) {
        this.status = status;
        return this;
    }

    public TemplateFormat getFormat() {
        return format;
    }

    public TerraformTemplateCreationData withFormat(TemplateFormat format) {
        this.format = format;
        return this;
    }

    public String getOwner() {
        return owner;
    }

    public TerraformTemplateCreationData withOwner(String owner) {
        this.owner = owner;
        return this;
    }

    public boolean isMultiStack() {
        return multiStack;
    }

    public TerraformTemplateCreationData withMultiStack(boolean multiStack) {
        this.multiStack = multiStack;
        return this;
    }

    public boolean isSystem() {
        return system;
    }

    public TerraformTemplateCreationData withSystem(boolean system) {
        this.system = system;
        return this;
    }

    public Map<String, Object> getMetadata() {
        return metadata;
    }

    public TerraformTemplateCreationData withMetadata(Map<String, Object> metadata) {
        this.metadata = metadata;
        return this;
    }
}

package team.syndicate.terraform.engine.terraform.integration.task;

import team.syndicate.terraform.engine.terraform.integration.IContextExtension;
import team.syndicate.terraform.engine.terraform.integration.model.TerraformUserVariable;

import java.util.Map;
import java.util.UUID;

public class ExecuteTerraformTaskRequest {

    private String id;
    private String cloud;
    private String tenantName;
    private String tenantDisplayName;
    private String templateName;
    private String templateId;
    private String stackId;
    private String requester;
    private String task;
    private Map<String, TerraformUserVariable> variables;
    private Map<String, Object> metadata;
    private IContextExtension contextExtension;

    public ExecuteTerraformTaskRequest() {
        this.id = UUID.randomUUID().toString();
    }

    public String getId() {
        return id;
    }

    public String getCloud() {
        return cloud;
    }

    public ExecuteTerraformTaskRequest withCloud(String cloud) {
        this.cloud = cloud;
        return this;
    }

    public String getTenantName() {
        return tenantName;
    }

    public ExecuteTerraformTaskRequest withTenantName(String tenantName) {
        this.tenantName = tenantName;
        return this;
    }

    public String getTenantDisplayName() {
        return tenantDisplayName;
    }

    public ExecuteTerraformTaskRequest withTenantDisplayName(String tenantDisplayName) {
        this.tenantDisplayName = tenantDisplayName;
        return this;
    }

    public String getTemplateName() {
        return templateName;
    }

    public ExecuteTerraformTaskRequest withTemplateName(String templateName) {
        this.templateName = templateName;
        return this;
    }

    public String getTemplateId() {
        return templateId;
    }

    public ExecuteTerraformTaskRequest withTemplateId(String templateId) {
        this.templateId = templateId;
        return this;
    }

    public String getStackId() {
        return stackId;
    }

    public ExecuteTerraformTaskRequest withStackId(String stackId) {
        this.stackId = stackId;
        return this;
    }

    public String getRequester() {
        return requester;
    }

    public ExecuteTerraformTaskRequest withRequester(String requester) {
        this.requester = requester;
        return this;
    }

    public String getTask() {
        return task;
    }

    public ExecuteTerraformTaskRequest withTask(TerraformTask task) {
        this.task = task.name();
        return this;
    }

    public ExecuteTerraformTaskRequest withTask(String task) {
        this.task = task;
        return this;
    }

    public Map<String, TerraformUserVariable> getVariables() {
        return variables;
    }

    public ExecuteTerraformTaskRequest withVariables(Map<String, TerraformUserVariable> variables) {
        this.variables = variables;
        return this;
    }

    public Map<String, Object> getMetadata() {
        return metadata;
    }

    public ExecuteTerraformTaskRequest withMetadata(Map<String, Object> metadata) {
        this.metadata = metadata;
        return this;
    }

    public IContextExtension getContextExtension() {
        return contextExtension;
    }

    public ExecuteTerraformTaskRequest withContextExtension(IContextExtension contextExtension) {
        this.contextExtension = contextExtension;
        return this;
    }
}

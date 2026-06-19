package team.syndicate.terraform.engine.terraform.integration;

import team.syndicate.terraform.engine.terraform.integration.model.ITerraformStackInfo;
import team.syndicate.terraform.engine.terraform.integration.model.ITerraformTemplateInfo;

import java.util.Optional;

public class TerraformPipeLineContext {

    private final String tenantName;
    private final ITerraformTemplateInfo template;
    private final ITerraformStackInfo stack;
    private final boolean stackReuse;
    private final boolean freshTemplateCopyRequired;
    private final IContextExtension contextExtension;

    public TerraformPipeLineContext(String tenantName,
                                    ITerraformTemplateInfo template,
                                    IContextExtension contextExtension) {
        this(tenantName, template, null, contextExtension);
    }

    public TerraformPipeLineContext(String tenantName,
                                    ITerraformTemplateInfo template,
                                    ITerraformStackInfo stack,
                                    IContextExtension contextExtension) {
        this(tenantName, template, stack, false, false, contextExtension);
    }

    public TerraformPipeLineContext(String tenantName,
                                    ITerraformTemplateInfo template,
                                    ITerraformStackInfo stack,
                                    boolean stackReuse,
                                    boolean freshTemplateCopyRequired,
                                    IContextExtension contextExtension) {
        this.tenantName = tenantName;
        this.template = template;
        this.stack = stack;
        this.stackReuse = stackReuse;
        this.freshTemplateCopyRequired = freshTemplateCopyRequired;
        this.contextExtension = contextExtension;
    }

    public String getTenantName() {
        return tenantName;
    }

    public ITerraformTemplateInfo getTemplate() {
        return template;
    }

    public ITerraformStackInfo getStack() {
        return stack;
    }

    public boolean isStackReuse() {
        return stackReuse;
    }

    public boolean isFreshTemplateCopyRequired() {
        return freshTemplateCopyRequired;
    }

    public String getTemplateId() {
        return template.getTemplateId();
    }

    public String getTemplateName() {
        return template.getName();
    }

    public boolean isMultiStack() {
        return template.isMultiStack();
    }

    public IContextExtension getContextExtension() {
        return contextExtension;
    }

    public String getStackId() {
        return Optional.ofNullable(stack)
                .map(ITerraformStackInfo::getStackId)
                .orElse(null);
    }
}

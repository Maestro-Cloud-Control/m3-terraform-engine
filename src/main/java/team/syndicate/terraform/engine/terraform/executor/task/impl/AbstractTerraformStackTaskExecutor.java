package team.syndicate.terraform.engine.terraform.executor.task.impl;

import team.syndicate.terraform.engine.terraform.exception.StackNotFoundException;
import team.syndicate.terraform.engine.terraform.executor.task.provider.TerraformTaskExecutorProviderConfiguration;
import team.syndicate.terraform.engine.terraform.integration.TerraformPipeLineContext;
import team.syndicate.terraform.engine.terraform.integration.manager.ITerraformStackInfoManager;
import team.syndicate.terraform.engine.terraform.integration.model.ITerraformStackInfo;
import team.syndicate.terraform.engine.terraform.integration.model.ITerraformTemplateInfo;
import team.syndicate.terraform.engine.terraform.integration.model.TemplateStatus;
import team.syndicate.terraform.engine.terraform.integration.model.TerraformTemplateUpdateContext;

import java.util.Map;
import java.util.Optional;

public abstract class AbstractTerraformStackTaskExecutor extends AbstractTerraformTaskExecutor {

    protected final ITerraformStackInfoManager stackInfoManager;

    protected AbstractTerraformStackTaskExecutor(TerraformTaskExecutorProviderConfiguration configuration) {
        super(configuration);
        this.stackInfoManager = configuration.getStackInfoManager();
    }

    @Override
    protected void updateStatus(TerraformPipeLineContext context, TemplateStatus newStatus) {
        final ITerraformStackInfo stack = context.getStack();
        stackInfoManager.updateStackStatus(stack, newStatus);

        if (!context.isMultiStack()) {
            super.updateStatus(context, newStatus);
        }
    }

    @Override
    protected Map<String, Object> getSecuredValues(TerraformPipeLineContext context) {
        final ITerraformTemplateInfo template = context.getTemplate();
        final ITerraformStackInfo stack = context.getStack();
        return sensitiveVariableManager.getStackSecrets(template, stack);
    }

    protected void updateStatusAndInfrastructureModification(TerraformPipeLineContext context, TemplateStatus newStatus) {
        updateStatusAndInfrastructureModification(context, newStatus, null);
    }

    protected void updateStatusAndInfrastructureModification(TerraformPipeLineContext context,
                                                             TemplateStatus newStatus,
                                                             String errorMessage) {
        final ITerraformStackInfo stack = context.getStack();
        stackInfoManager.updateStackStatus(stack, newStatus, errorMessage, true);

        if (!context.isMultiStack()) {
            super.updateStatusAndInfrastructureModification(context);
        }
    }

    protected void populateWithStackInfo(final ITerraformTemplateInfo templateInfo, final ITerraformStackInfo stackInfo) {
        final TerraformTemplateUpdateContext updateContext = new TerraformTemplateUpdateContext()
                .withNewStackId(Optional.ofNullable(stackInfo).map(ITerraformStackInfo::getStackId).orElse(null))
                .withNewStackCreationTimestamp(Optional.ofNullable(stackInfo).map(ITerraformStackInfo::getCreationTimestamp).orElse(0L))
                .withNewStackModificationTimestamp(Optional.ofNullable(stackInfo).map(ITerraformStackInfo::getLastModificationTimestamp).orElse(0L));
        templateInfoManager.updateTemplate(templateInfo, updateContext);
    }

    protected ITerraformStackInfo getStack(final String stackId) {
        return stackInfoManager.getStack(stackId)
                .orElseThrow(() -> new StackNotFoundException(String.format("Stack '%s' not found", stackId)));
    }
}

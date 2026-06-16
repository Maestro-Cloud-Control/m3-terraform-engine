package team.syndicate.terraform.engine.terraform.integration.manager;

import team.syndicate.terraform.engine.terraform.integration.IContextExtension;
import team.syndicate.terraform.engine.terraform.integration.model.ITerraformStackInfo;
import team.syndicate.terraform.engine.terraform.integration.model.ITerraformTemplateInfo;
import team.syndicate.terraform.engine.terraform.integration.model.TemplateStatus;
import team.syndicate.terraform.engine.terraform.integration.model.TerraformUserVariable;

import java.util.Map;
import java.util.Optional;

public interface ITerraformStackInfoManager {

    ITerraformStackInfo createStack(ITerraformTemplateInfo terraformTemplate,
                                    final String tenantName,
                                    IContextExtension contextExtension);

    Optional<ITerraformStackInfo> getSingleStack(ITerraformTemplateInfo terraformTemplateInfo);

    Optional<ITerraformStackInfo> getStack(String stackId);

    void updateStackStatus(ITerraformStackInfo stackInfo, TemplateStatus newStatus);

    void updateStackStatus(ITerraformStackInfo stackInfo, TemplateStatus newStatus, String errorMessage, boolean updateModificationTimestamp);

    void updateStackVariables(ITerraformStackInfo stackInfo, Map<String, TerraformUserVariable> newVariables);

    void deleteStack(ITerraformStackInfo stackInfo);

    void actualizeStackInfo(ITerraformStackInfo stackInfo, ITerraformTemplateInfo templateInfo, IContextExtension contextExtension);

    void updateStackOutput(ITerraformStackInfo stackInfo, Map<String, Object> output);
}

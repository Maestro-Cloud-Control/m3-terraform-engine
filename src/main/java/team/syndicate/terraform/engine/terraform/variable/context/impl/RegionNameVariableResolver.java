package team.syndicate.terraform.engine.terraform.variable.context.impl;

import team.syndicate.terraform.engine.terraform.integration.IContextExtension;
import team.syndicate.terraform.engine.terraform.integration.IRegionContextExtension;
import team.syndicate.terraform.engine.terraform.integration.task.ExecuteTerraformTaskRequest;
import team.syndicate.terraform.engine.terraform.variable.context.AbstractContextVariableResolver;
import team.syndicate.terraform.engine.terraform.variable.context.IConditionalContextVariableResolver;

public class RegionNameVariableResolver extends AbstractContextVariableResolver implements IConditionalContextVariableResolver {

    public static final String VARIABLE_NAME = "m3_regionName";

    public RegionNameVariableResolver() {
        super(VARIABLE_NAME);
    }

    @Override
    public Object resolve(final ExecuteTerraformTaskRequest task) {
        final IContextExtension contextExtension = task.getContextExtension();
        if (contextExtension instanceof IRegionContextExtension regionContextExtension) {
            return regionContextExtension.getRegionName();
        }
        return null;
    }
}

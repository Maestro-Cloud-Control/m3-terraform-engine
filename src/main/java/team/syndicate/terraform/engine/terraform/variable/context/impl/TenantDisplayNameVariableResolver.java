package team.syndicate.terraform.engine.terraform.variable.context.impl;

import team.syndicate.terraform.engine.terraform.integration.task.ExecuteTerraformTaskRequest;
import team.syndicate.terraform.engine.terraform.variable.context.AbstractContextVariableResolver;

public class TenantDisplayNameVariableResolver extends AbstractContextVariableResolver {

    public static final String VARIABLE_NAME = "m3_tenantName";

    public TenantDisplayNameVariableResolver() {
        super(VARIABLE_NAME);
    }

    @Override
    public Object resolve(final ExecuteTerraformTaskRequest task) {
        return task.getTenantDisplayName();
    }
}

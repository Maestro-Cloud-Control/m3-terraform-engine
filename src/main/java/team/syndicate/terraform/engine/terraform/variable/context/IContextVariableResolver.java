package team.syndicate.terraform.engine.terraform.variable.context;

import team.syndicate.terraform.engine.terraform.integration.model.TerraformVariableType;
import team.syndicate.terraform.engine.terraform.integration.task.ExecuteTerraformTaskRequest;

public interface IContextVariableResolver {

    String getVariableName();

    boolean accept(String name, TerraformVariableType type, Object defaultValue, Object value);

    Object resolve(ExecuteTerraformTaskRequest task);
}

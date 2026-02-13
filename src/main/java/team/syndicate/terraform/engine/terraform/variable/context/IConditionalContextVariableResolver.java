package team.syndicate.terraform.engine.terraform.variable.context;

import team.syndicate.terraform.engine.terraform.integration.model.TerraformVariableType;

public interface IConditionalContextVariableResolver extends IContextVariableResolver {

    default boolean accept(String name, TerraformVariableType type, Object defaultValue, Object value, boolean acceptanceCondition) {
        if (acceptanceCondition) {
            return accept(name, type, defaultValue, value);
        }
        return false;
    }
}

package team.syndicate.terraform.engine.terraform.variable.context;

import team.syndicate.terraform.engine.terraform.integration.model.TerraformVariableType;

import java.util.Objects;

public abstract class AbstractContextVariableResolver implements IContextVariableResolver {

    private final String variableName;
    private final TerraformVariableType variableType;

    protected AbstractContextVariableResolver(String variableName) {
        this(variableName, TerraformVariableType.STRING);
    }

    protected AbstractContextVariableResolver(String variableName, TerraformVariableType variableType) {
        this.variableName = variableName;
        this.variableType = variableType;
    }

    @Override
    public String getVariableName() {
        return variableName;
    }

    @Override
    public boolean accept(String name, TerraformVariableType type, Object defaultValue, Object value) {
        if (!Objects.equals(variableName, name) || !Objects.equals(variableType, type)) {
            return false;
        }
        if (Objects.nonNull(defaultValue)) {
            return false;
        }
        return Objects.isNull(value);
    }
}

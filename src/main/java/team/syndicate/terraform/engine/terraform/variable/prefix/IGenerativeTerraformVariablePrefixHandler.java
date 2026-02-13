package team.syndicate.terraform.engine.terraform.variable.prefix;

import team.syndicate.terraform.engine.terraform.exception.VariableValidationException;
import team.syndicate.terraform.engine.terraform.integration.model.TerraformTemplateVariable;
import team.syndicate.terraform.engine.terraform.integration.model.TerraformVariableType;

import java.util.Collection;
import java.util.Objects;

public interface IGenerativeTerraformVariablePrefixHandler extends ITerraformVariablePrefixHandler {

    boolean accept(String variableName, TerraformVariableType type, Object defaultValue, Object value);

    Object generateValue();

    @Override
    default void validate(final TerraformTemplateVariable templateVariable,
                          final Collection<ITerraformVariablePrefixHandler> handlers) {
        if (Objects.nonNull(templateVariable.getDefaultValue())) {
            return;
        }
        final long generativePrefixHandlers = handlers.stream()
                .filter(IGenerativeTerraformVariablePrefixHandler.class::isInstance)
                .count();
        if (generativePrefixHandlers > 1) {
            throw new VariableValidationException(
                    String.format("Template variable %s has more than one generative variable prefix", templateVariable.getName()));
        }
    }
}

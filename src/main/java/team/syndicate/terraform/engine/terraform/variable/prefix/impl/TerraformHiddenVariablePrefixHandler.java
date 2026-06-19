package team.syndicate.terraform.engine.terraform.variable.prefix.impl;

import team.syndicate.terraform.engine.terraform.exception.VariableValidationException;
import team.syndicate.terraform.engine.terraform.integration.model.TerraformTemplateVariable;
import team.syndicate.terraform.engine.terraform.variable.prefix.AbstractTerraformVariablePrefixHandler;
import team.syndicate.terraform.engine.terraform.variable.prefix.IGenerativeTerraformVariablePrefixHandler;
import team.syndicate.terraform.engine.terraform.variable.prefix.IInputFilterVariablePrefixHandler;
import team.syndicate.terraform.engine.terraform.variable.prefix.ITerraformVariablePrefixHandler;
import team.syndicate.terraform.engine.utils.VariableUtils;

import java.util.Collection;
import java.util.Objects;

public class TerraformHiddenVariablePrefixHandler extends AbstractTerraformVariablePrefixHandler
        implements IInputFilterVariablePrefixHandler {


    public TerraformHiddenVariablePrefixHandler() {
        super(VariableUtils.HIDDEN_VARIABLE_FLAG);
    }

    @Override
    public boolean acceptInput(final String variableName) {
        return !super.accept(variableName);
    }

    @Override
    public void validate(final TerraformTemplateVariable templateVariable,
                         final Collection<ITerraformVariablePrefixHandler> handlers) {
        if (Objects.nonNull(templateVariable.getDefaultValue())) {
            return;
        }
        final boolean hasGenerativeHandler = handlers.stream()
                .anyMatch(IGenerativeTerraformVariablePrefixHandler.class::isInstance);
        if (!hasGenerativeHandler) {
            throw new VariableValidationException(String.format(
                    "Template variable %s is marked as hidden and should be marked with generative prefix or have default value",
                    templateVariable.getName()));
        }
    }
}

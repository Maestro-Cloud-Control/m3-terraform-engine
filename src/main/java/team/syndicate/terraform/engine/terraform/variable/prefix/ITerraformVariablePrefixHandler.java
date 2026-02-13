package team.syndicate.terraform.engine.terraform.variable.prefix;

import team.syndicate.terraform.engine.terraform.integration.model.TerraformTemplateVariable;

import java.util.Collection;

public interface ITerraformVariablePrefixHandler {

    boolean accept(String variableName);

    void validate(TerraformTemplateVariable templateVariable, Collection<ITerraformVariablePrefixHandler> handlers);
}

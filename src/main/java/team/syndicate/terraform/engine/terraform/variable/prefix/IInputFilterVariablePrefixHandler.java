package team.syndicate.terraform.engine.terraform.variable.prefix;

public interface IInputFilterVariablePrefixHandler extends ITerraformVariablePrefixHandler {

    boolean acceptInput(final String variableName);
}

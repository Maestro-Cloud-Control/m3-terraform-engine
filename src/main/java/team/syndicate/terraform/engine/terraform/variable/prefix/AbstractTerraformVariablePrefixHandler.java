package team.syndicate.terraform.engine.terraform.variable.prefix;

import team.syndicate.terraform.engine.utils.VariableUtils;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public abstract class AbstractTerraformVariablePrefixHandler implements ITerraformVariablePrefixHandler {

    private final String flag;

    protected AbstractTerraformVariablePrefixHandler(String flag) {
        this.flag = flag;
    }

    @Override
    public boolean accept(final String variableName) {
        return VariableUtils.isVariableRelatedToPrefix(variableName, flag);
    }
}

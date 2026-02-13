package team.syndicate.terraform.engine.terraform.variable.prefix;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public abstract class AbstractTerraformVariablePrefixHandler implements ITerraformVariablePrefixHandler {

    private static final Pattern VARIABLE_PREFIX_NAME_PATTERN = Pattern.compile("(m3[a-z]*_)\\w*");

    private final String flag;

    protected AbstractTerraformVariablePrefixHandler(String flag) {
        this.flag = flag;
    }

    @Override
    public boolean accept(final String variableName) {
        final Matcher matcher = VARIABLE_PREFIX_NAME_PATTERN.matcher(variableName);
        if (!matcher.matches()) {
            return false;
        }
        return matcher.group(1).contains(flag);
    }
}

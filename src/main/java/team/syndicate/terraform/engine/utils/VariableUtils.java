package team.syndicate.terraform.engine.utils;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * @author Serhii Akhmetshin
 * Created: 07/04/2026
 */
public class VariableUtils {
    public static final Pattern VARIABLE_PREFIX_NAME_PATTERN = Pattern.compile("(m3[a-z]*_)\\w*");

    public static final String AUTOGEN_VARIABLE_FLAG = "a";
    public static final String EMAIL_VARIABLE_FLAG = "e";
    public static final String HIDDEN_VARIABLE_FLAG = "h";


    public static boolean isVariableRelatedToPrefix(final String variable, final String prefixFlag) {
        final Matcher matcher = VARIABLE_PREFIX_NAME_PATTERN.matcher(variable);
        if (!matcher.matches()) {
            return false;
        }
        return matcher.group(1).contains(prefixFlag);
    }
}

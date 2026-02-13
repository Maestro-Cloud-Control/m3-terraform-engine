package team.syndicate.terraform.engine.utils;

import java.util.Optional;

public final class StringUtils {

    private StringUtils() {
        throw new UnsupportedOperationException("Class is not designed for an instantiation");
    }

    public static boolean isBlank(final String string) {
        return Optional.ofNullable(string).map(String::isBlank).orElse(true);
    }

    public static boolean isNotBlank(final String string) {
        return !isBlank(string);
    }
}

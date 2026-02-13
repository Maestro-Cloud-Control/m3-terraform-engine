package team.syndicate.terraform.engine.utils;

import java.util.Arrays;

public final class SecurityUtils {

    private SecurityUtils() {
        throw new UnsupportedOperationException("Class is  not designed for an instantiation");
    }

    public static void clearSensitiveData(char[] sensitiveData) {
        Arrays.fill(sensitiveData, '*');
    }
}

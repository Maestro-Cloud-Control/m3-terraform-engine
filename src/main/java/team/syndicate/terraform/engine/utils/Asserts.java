package team.syndicate.terraform.engine.utils;

public final class Asserts {

    private Asserts() {
        throw new UnsupportedOperationException("Class is not designed for an instantiation");
    }

    public static void notBlank(String paramValue, String paramName) {
        if (StringUtils.isBlank(paramValue)) {
            throw new IllegalArgumentException(String.format("%s cannot be null or empty", paramName));
        }
    }

    public static void notNull(Object object, String paramName) {
        if (object == null) {
            throw new IllegalArgumentException(String.format("%s cannot be null", paramName));
        }
    }
}

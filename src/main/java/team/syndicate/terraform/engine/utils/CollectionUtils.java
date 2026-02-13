package team.syndicate.terraform.engine.utils;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;

public final class CollectionUtils {

    private CollectionUtils() {
        throw new UnsupportedOperationException("Class is not designed for an instantiation");
    }

    public static boolean isEmpty(Collection<?> collection) {
        return Optional.ofNullable(collection).map(Collection::isEmpty).orElse(true);
    }

    public static boolean isNotEmpty(Collection<?> collection) {
        return !isEmpty(collection);
    }

    public static boolean isEmpty(Map<?, ?> map) {
        return Optional.ofNullable(map).map(Map::isEmpty).orElse(true);
    }

    public static boolean isNotEmpty(Map<?, ?> map) {
        return !isEmpty(map);
    }
}

package team.syndicate.terraform.engine.terraform.integration;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class ContextExtensionTypeRegistry {

    private static final Map<String, Class<? extends IContextExtension>> REGISTRY = new ConcurrentHashMap<>();

    static {
        register("metadata", MetadataContextExtension.class);
        register("system", SystemContextExtension.class);
    }

    public static void register(String typeName, Class<? extends IContextExtension> extensionClass) {
        REGISTRY.put(typeName, extensionClass);
    }

    public static Class<? extends IContextExtension> getType(String typeName) {
        return REGISTRY.get(typeName);
    }

    public static Set<String> getRegisteredTypes() {
        return REGISTRY.keySet();
    }
}

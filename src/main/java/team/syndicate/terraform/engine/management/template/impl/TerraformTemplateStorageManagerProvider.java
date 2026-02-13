package team.syndicate.terraform.engine.management.template.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import team.syndicate.terraform.engine.management.template.ITerraformTemplateStorageManager;
import team.syndicate.terraform.engine.management.template.ITerraformTemplateStorageManagerProvider;
import team.syndicate.terraform.engine.terraform.integration.model.TerraformTemplateStorageType;

import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class TerraformTemplateStorageManagerProvider implements ITerraformTemplateStorageManagerProvider {

    private final Map<TerraformTemplateStorageType, ITerraformTemplateStorageManager> storageManagers;

    @Autowired
    public TerraformTemplateStorageManagerProvider(List<ITerraformTemplateStorageManager> storageManagers) {
        final Map<TerraformTemplateStorageType, ITerraformTemplateStorageManager> storageManagersMap =
                new EnumMap<>(TerraformTemplateStorageType.class);
        for (ITerraformTemplateStorageManager manager : storageManagers) {
            Collection<TerraformTemplateStorageType> supportedStorageTypes = manager.getSupportedStorageTypes();
            for (TerraformTemplateStorageType storageType : supportedStorageTypes) {
                storageManagersMap.put(storageType, manager);
            }
        }
        this.storageManagers = Collections.unmodifiableMap(storageManagersMap);
    }

    @Override
    public ITerraformTemplateStorageManager provideStorageManager(TerraformTemplateStorageType storageType) {
        return Optional.ofNullable(storageManagers.get(storageType))
                .orElseThrow(() -> new IllegalStateException(String.format("Storage manager for storage type %s not found", storageType)));
    }
}

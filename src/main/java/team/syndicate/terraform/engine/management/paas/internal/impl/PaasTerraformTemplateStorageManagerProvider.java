package team.syndicate.terraform.engine.management.paas.internal.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import team.syndicate.terraform.engine.management.paas.internal.IPaasTerraformTemplateStorageManagerProvider;
import team.syndicate.terraform.engine.management.paas.internal.SupportsPaasRegistration;
import team.syndicate.terraform.engine.terraform.integration.model.TerraformTemplateStorageType;

import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class PaasTerraformTemplateStorageManagerProvider implements IPaasTerraformTemplateStorageManagerProvider {

    private final Map<TerraformTemplateStorageType, SupportsPaasRegistration> supportPaasStorageManagers;

    @Autowired
    public PaasTerraformTemplateStorageManagerProvider(List<SupportsPaasRegistration> storageManagers) {
        final Map<TerraformTemplateStorageType, SupportsPaasRegistration> paasManagersMap =
                new EnumMap<>(TerraformTemplateStorageType.class);
        for (SupportsPaasRegistration manager : storageManagers) {
            final Collection<TerraformTemplateStorageType> supportedStorageTypes = manager.getSupportedStorageTypes();
            for (TerraformTemplateStorageType storageType : supportedStorageTypes) {
                paasManagersMap.put(storageType, manager);
            }
        }
        this.supportPaasStorageManagers = Collections.unmodifiableMap(paasManagersMap);
    }


    @Override
    public SupportsPaasRegistration providePaasStorageManager(TerraformTemplateStorageType storageType) {
        return Optional.ofNullable(supportPaasStorageManagers.get(storageType))
                .orElseThrow(() -> new IllegalStateException(String.format("Storage manager with PaaS support for storage type %s not found", storageType)));
    }
}

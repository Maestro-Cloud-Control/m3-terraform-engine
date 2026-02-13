package team.syndicate.terraform.engine.management.webhook.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import team.syndicate.terraform.engine.management.webhook.IWebhookStorageManagerProvider;
import team.syndicate.terraform.engine.management.webhook.SupportsTerraformWebhook;
import team.syndicate.terraform.engine.terraform.integration.model.TerraformTemplateStorageType;

import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class WebhookStorageManagerProvider implements IWebhookStorageManagerProvider {

    private final Map<TerraformTemplateStorageType, SupportsTerraformWebhook> supportWebhookStorageManagers;

    @Autowired
    public WebhookStorageManagerProvider(List<SupportsTerraformWebhook> storageManagers) {
        final Map<TerraformTemplateStorageType, SupportsTerraformWebhook> webhookManagersMap =
                new EnumMap<>(TerraformTemplateStorageType.class);
        for (SupportsTerraformWebhook manager : storageManagers) {
            Collection<TerraformTemplateStorageType> supportedStorageTypes = manager.getSupportedStorageTypes();
            for (TerraformTemplateStorageType storageType : supportedStorageTypes) {
                webhookManagersMap.put(storageType, manager);
            }
        }
        this.supportWebhookStorageManagers = Collections.unmodifiableMap(webhookManagersMap);
    }

    @Override
    public SupportsTerraformWebhook provideWebhookStorageManager(TerraformTemplateStorageType storageType) {
        return Optional.ofNullable(supportWebhookStorageManagers.get(storageType))
                .orElseThrow(() -> new IllegalStateException(String.format("Storage manager with webhook support for storage type %s not found", storageType)));
    }
}

package team.syndicate.terraform.engine.terraform.integration;

import java.util.Map;

public class MetadataContextExtension implements IContextExtension {

    private String tenantName;
    private Map<String, Object> metadata;

    public String getTenantName() {
        return tenantName;
    }

    public MetadataContextExtension withTenantName(String tenantName) {
        this.tenantName = tenantName;
        return this;
    }

    public Map<String, Object> getMetadata() {
        return metadata;
    }

    public MetadataContextExtension withMetadata(Map<String, Object> metadata) {
        this.metadata = metadata;
        return this;
    }

    @Override
    public String getName() {
        return "metadata";
    }

    @Override
    public String getExecutionDirectoryPath() {
        return getTenantName(); // mimics default behavior
    }

    @Override
    public String getFileStorageDirectoryPath() {
        return getTenantName(); // mimics default behavior
    }
}

package team.syndicate.terraform.engine.management.model.internal;

import team.syndicate.terraform.engine.management.interfaces.model.ITenantInfo;

public class TenantInfo implements ITenantInfo {

    private final String tenantName;
    private final String tenantDisplayName;
    private final String cloud;

    public TenantInfo(String tenantName, String tenantDisplayName, String cloud) {
        this.tenantName = tenantName;
        this.tenantDisplayName = tenantDisplayName;
        this.cloud = cloud;
    }

    @Override
    public String getName() {
        return tenantName;
    }

    @Override
    public String getDisplayName() {
        return tenantDisplayName;
    }

    @Override
    public String getCloud() {
        return cloud;
    }
}

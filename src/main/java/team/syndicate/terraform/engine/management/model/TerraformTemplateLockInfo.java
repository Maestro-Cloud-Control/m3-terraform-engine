package team.syndicate.terraform.engine.management.model;

import java.util.Date;

public class TerraformTemplateLockInfo {

    private final boolean sealed;
    private final String description;
    private final Date expiration;
    private final String requester;

    public TerraformTemplateLockInfo(boolean sealed, String description, Date expiration, String requester) {
        this.sealed = sealed;
        this.description = description;
        this.expiration = expiration;
        this.requester = requester;
    }

    public boolean isSealed() {
        return sealed;
    }

    public String getDescription() {
        return description;
    }

    public Date getExpiration() {
        return expiration;
    }

    public String getRequester() {
        return requester;
    }
}

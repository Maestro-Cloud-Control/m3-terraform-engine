package team.syndicate.terraform.engine.terraform.integration.model;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Map;

public class TerraformTemplateStorageInfo {

    @JsonProperty(Fields.STORAGE_TYPE)
    private TerraformTemplateStorageType storageType;
    @JsonProperty(Fields.STORAGE_PARAMS)
    private Map<String, String> storageParams;

    public TerraformTemplateStorageType getStorageType() {
        return storageType;
    }

    public TerraformTemplateStorageInfo withStorageType(TerraformTemplateStorageType storageType) {
        this.storageType = storageType;
        return this;
    }

    public Map<String, String> getStorageParams() {
        return storageParams;
    }

    public TerraformTemplateStorageInfo withStorageParams(Map<String, String> storageParams) {
        this.storageParams = storageParams;
        return this;
    }

    public static final class Fields {
        public static final String STORAGE_TYPE = "storageType";
        public static final String STORAGE_PARAMS = "storageParams";

        // git storage params
        public static final String GIT_URL = "url";
        public static final String GIT_BRANCH = "branch";
        public static final String GIT_SUB_DIRECTORY = "subDirectory";

        // webhook storage params
        public static final String WEBHOOK_ACTION = "webhookAction";
        public static final String WEBHOOK_ID = "webhookId";

        // S3 storage params
        public static final String BUCKET_NAME = "bucketName";
        public static final String PREFIX = "prefix";
        public static final String REGION = "region";
        public static final String PARENT_ID = "parentId";
        public static final String CREATE_COPY = "createCopy";

        private Fields() {
            throw new UnsupportedOperationException("Class is not designed for an instantiation");
        }
    }
}

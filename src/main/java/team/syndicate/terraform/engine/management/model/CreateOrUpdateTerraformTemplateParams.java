package team.syndicate.terraform.engine.management.model;

import team.syndicate.terraform.engine.terraform.integration.model.TerraformTemplateStorageType;
import team.syndicate.terraform.engine.terraform.integration.model.TerraformUserVariable;

import java.util.Map;

public class CreateOrUpdateTerraformTemplateParams {

    private final String templateName;
    private final String description;
    private final boolean multiStack;
    private final boolean systemTemplate;
    private final Map<String, TerraformUserVariable> variables;
    private final StorageSpecificInfo storageSpecificInfo;
    private final Map<String, Object> metadata;

    private CreateOrUpdateTerraformTemplateParams(InternalStorageParamsBuilder internalStorageParamsBuilder) {
        Builder builder = internalStorageParamsBuilder.builder;
        this.templateName = builder.templateName;
        this.description = builder.description;
        this.multiStack = builder.multiStack;
        this.systemTemplate = builder.systemTemplate;
        this.variables = builder.variables;
        this.metadata = builder.metadata;
        this.storageSpecificInfo = new InternalStorageSpecificInfo(internalStorageParamsBuilder);
    }

    private CreateOrUpdateTerraformTemplateParams(GitStorageParamsBuilder gitStorageParamsBuilder) {
        Builder builder = gitStorageParamsBuilder.builder;
        this.templateName = builder.templateName;
        this.description = builder.description;
        this.multiStack = builder.multiStack;
        this.systemTemplate = builder.systemTemplate;
        this.variables = builder.variables;
        this.metadata = builder.metadata;
        this.storageSpecificInfo = new GitStorageSpecificInfo(gitStorageParamsBuilder);
    }

    private CreateOrUpdateTerraformTemplateParams(S3StorageParamsBuilder s3StorageParamsBuilder) {
        Builder builder = s3StorageParamsBuilder.builder;
        this.templateName = builder.templateName;
        this.description = builder.description;
        this.multiStack = builder.multiStack;
        this.systemTemplate = builder.systemTemplate;
        this.variables = builder.variables;
        this.metadata = builder.metadata;
        this.storageSpecificInfo = new S3StorageSpecificInfo(s3StorageParamsBuilder);
    }

    public static Builder builder() {
        return new Builder();
    }

    public String getTemplateName() {
        return templateName;
    }

    public String getDescription() {
        return description;
    }

    public boolean isMultiStack() {
        return multiStack;
    }

    public boolean isSystemTemplate() {
        return systemTemplate;
    }

    public Map<String, TerraformUserVariable> getVariables() {
        return variables;
    }

    public StorageSpecificInfo getStorageInfo() {
        return storageSpecificInfo;
    }

    public Map<String, Object> getMetadata() {
        return metadata;
    }

    public static class StorageSpecificInfo {

        private final TerraformTemplateStorageType storageType;

        StorageSpecificInfo(TerraformTemplateStorageType storageType) {
            this.storageType = storageType;
        }

        public TerraformTemplateStorageType getStorageType() {
            return storageType;
        }
    }

    public static class SupportWebhookStorageInfo extends StorageSpecificInfo {
        private final String webHookAction;

        SupportWebhookStorageInfo(TerraformTemplateStorageType storageType,
                                  String webHookAction) {
            super(storageType);
            this.webHookAction = webHookAction;
        }

        public String getWebHookAction() {
            return webHookAction;
        }
    }

    public static final class InternalStorageSpecificInfo extends StorageSpecificInfo {
        private final String templateContent;
        private final boolean preUploaded;

        private InternalStorageSpecificInfo(InternalStorageParamsBuilder builder) {
            super(TerraformTemplateStorageType.INTERNAL_STORAGE);
            this.templateContent = builder.templateContent;
            this.preUploaded = builder.preUploaded;
        }

        public String getTemplateContent() {
            return templateContent;
        }

        public boolean isPreUploaded() {
            return preUploaded;
        }
    }

    public static final class GitStorageSpecificInfo extends SupportWebhookStorageInfo {
        private final String gitUrl;
        private final String gitToken;
        private final String gitBranch;
        private final String gitSubFolder;

        private GitStorageSpecificInfo(GitStorageParamsBuilder builder) {
            super(builder.gitProvider, builder.gitWebHookAction);
            this.gitUrl = builder.gitUrl;
            this.gitToken = builder.gitToken;
            this.gitBranch = builder.gitBranch;
            this.gitSubFolder = builder.gitSubFolder;
        }

        public String getGitUrl() {
            return gitUrl;
        }

        public String getGitToken() {
            return gitToken;
        }

        public String getGitBranch() {
            return gitBranch;
        }

        public String getGitSubFolder() {
            return gitSubFolder;
        }
    }

    public static final class S3StorageSpecificInfo extends StorageSpecificInfo {
        private final String bucketName;
        private final String prefix;
        private final String region;
        private final String parentId;
        private final boolean createCopy;

        private S3StorageSpecificInfo(S3StorageParamsBuilder builder) {
            super(TerraformTemplateStorageType.S3);
            this.bucketName = builder.bucketName;
            this.prefix = builder.prefix;
            this.region = builder.region;
            this.parentId = builder.parentId;
            this.createCopy = builder.createCopy;
        }

        public String getBucketName() {
            return bucketName;
        }

        public String getPrefix() {
            return prefix;
        }

        public String getRegion() {
            return region;
        }

        public String getParentId() {
            return parentId;
        }

        public boolean isCreateCopy() {
            return createCopy;
        }
    }

    public static final class Builder {
        private String templateName;
        private String description;
        private boolean multiStack;
        private boolean systemTemplate;
        private Map<String, TerraformUserVariable> variables;
        private Map<String, Object> metadata;

        public Builder withTemplateName(String templateName) {
            this.templateName = templateName;
            return this;
        }

        public Builder withDescription(String description) {
            this.description = description;
            return this;
        }

        public Builder withMultiStack(boolean multiStack) {
            this.multiStack = multiStack;
            return this;
        }

        public Builder withSystemTemplate(boolean systemTemplate) {
            this.systemTemplate = systemTemplate;
            return this;
        }

        public Builder withVariables(Map<String, TerraformUserVariable> variables) {
            this.variables = variables;
            return this;
        }

        public Builder withMetadata(Map<String, Object> metadata) {
            this.metadata = metadata;
            return this;
        }

        public InternalStorageParamsBuilder withInternalStorage() {
            return new InternalStorageParamsBuilder(this);
        }

        public GitStorageParamsBuilder withGitStorage() {
            return new GitStorageParamsBuilder(this);
        }

        public S3StorageParamsBuilder withS3Storage() {
            return new S3StorageParamsBuilder(this);
        }
    }

    public static final class InternalStorageParamsBuilder {

        private final Builder builder;
        private String templateContent;
        private boolean preUploaded;

        private InternalStorageParamsBuilder(Builder builder) {
            this.builder = builder;
        }

        public InternalStorageParamsBuilder withTemplateContent(String templateContent) {
            this.templateContent = templateContent;
            return this;
        }

        public InternalStorageParamsBuilder withPreUploaded(boolean preUploaded) {
            this.preUploaded = preUploaded;
            return this;
        }

        public CreateOrUpdateTerraformTemplateParams build() {
            return new CreateOrUpdateTerraformTemplateParams(this);
        }
    }

    public static final class GitStorageParamsBuilder {

        private final Builder builder;
        private TerraformTemplateStorageType gitProvider;
        private String gitUrl;
        private String gitToken;
        private String gitBranch;
        private String gitSubFolder;
        private String gitWebHookAction;

        private GitStorageParamsBuilder(Builder builder) {
            this.builder = builder;
        }

        public GitStorageParamsBuilder withGitProvider(TerraformTemplateStorageType gitProvider) {
            this.gitProvider = gitProvider;
            return this;
        }

        public GitStorageParamsBuilder withGitUrl(String gitUrl) {
            this.gitUrl = gitUrl;
            return this;
        }

        public GitStorageParamsBuilder withGitToken(String gitToken) {
            this.gitToken = gitToken;
            return this;
        }

        public GitStorageParamsBuilder withGitBranch(String gitBranch) {
            this.gitBranch = gitBranch;
            return this;
        }

        public GitStorageParamsBuilder withGitSubFolder(String gitSubFolder) {
            this.gitSubFolder = gitSubFolder;
            return this;
        }

        public GitStorageParamsBuilder withGitWebHookAction(String gitWebHookAction) {
            this.gitWebHookAction = gitWebHookAction;
            return this;
        }

        public CreateOrUpdateTerraformTemplateParams build() {
            return new CreateOrUpdateTerraformTemplateParams(this);
        }
    }

    public static final class S3StorageParamsBuilder {

        private final Builder builder;
        private String bucketName;
        private String prefix;
        private String region;
        private String parentId;
        private boolean createCopy;

        private S3StorageParamsBuilder(Builder builder) {
            this.builder = builder;
        }

        public S3StorageParamsBuilder withBucketName(String bucketName) {
            this.bucketName = bucketName;
            return this;
        }

        public S3StorageParamsBuilder withPrefix(String prefix) {
            this.prefix = prefix;
            return this;
        }

        public S3StorageParamsBuilder withRegion(String region) {
            this.region = region;
            return this;
        }

        public S3StorageParamsBuilder withParentId(String parentId) {
            this.parentId = parentId;
            return this;
        }

        public S3StorageParamsBuilder withCreateCopy(boolean createCopy) {
            this.createCopy = createCopy;
            return this;
        }

        public CreateOrUpdateTerraformTemplateParams build() {
            return new CreateOrUpdateTerraformTemplateParams(this);
        }
    }
}

package team.syndicate.terraform.engine.terraform.integration;

public record SystemContextExtension(String basePath) implements IContextExtension {

    @Override
    public String getName() {
        return "system";
    }

    @Override
    public String getExecutionDirectoryPath() {
        return basePath;
    }

    @Override
    public String getFileStorageDirectoryPath() {
        return basePath;
    }
}

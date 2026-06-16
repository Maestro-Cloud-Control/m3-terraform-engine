package team.syndicate.terraform.engine.terraform.integration;

public interface IContextExtension {

    String getName();

    String getExecutionDirectoryPath();

    String getFileStorageDirectoryPath();
}

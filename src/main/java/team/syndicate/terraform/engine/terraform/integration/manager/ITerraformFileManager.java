package team.syndicate.terraform.engine.terraform.integration.manager;

import team.syndicate.terraform.engine.terraform.integration.TerraformPipeLineContext;

import java.io.File;
import java.io.InputStream;

public interface ITerraformFileManager {

    void uploadTemplateDirectory(TerraformPipeLineContext context, File executionDirectory);

    void saveExecutionFile(TerraformPipeLineContext context, String fileName, File executionDirectory);

    void downloadExecutionFile(TerraformPipeLineContext context, String fileName, File executionDirectory);

    InputStream readExecutionFile(TerraformPipeLineContext context, String fileName);

    void copyExecutionFile(TerraformPipeLineContext context, String fileName);

    void saveExecutionLog(TerraformPipeLineContext context, String command, String log);

    void saveExecutionLog(TerraformPipeLineContext context, String command,
                          InputStream inputStream, long size);

    void saveResourcesInfo(TerraformPipeLineContext context, InputStream inputStream, long size);

    void clearStackDirectory(TerraformPipeLineContext context);
}

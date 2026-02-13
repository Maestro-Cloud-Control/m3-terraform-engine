package team.syndicate.terraform.engine.terraform.integration.manager;

import team.syndicate.terraform.engine.terraform.integration.TerraformPipeLineContext;

import java.io.File;

@FunctionalInterface
public interface ITerraformTemplateDownloader {

    File downloadTemplate(TerraformPipeLineContext context, File targetDirectory);
}

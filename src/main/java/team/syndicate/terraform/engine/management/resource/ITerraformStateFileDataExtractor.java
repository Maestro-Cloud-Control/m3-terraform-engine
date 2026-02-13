package team.syndicate.terraform.engine.management.resource;

import team.syndicate.terraform.engine.management.interfaces.service.ITerraformStateFileResourceParser;
import team.syndicate.terraform.engine.terraform.integration.TerraformPipeLineContext;

@FunctionalInterface
public interface ITerraformStateFileDataExtractor {

    <R> R extract(TerraformPipeLineContext context,
                  ITerraformStateFileResourceParser<R> resourceParser);
}

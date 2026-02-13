package team.syndicate.terraform.engine.management.interfaces.service;

import team.syndicate.terraform.engine.management.model.TerraformStateFileDto;

@FunctionalInterface
public interface ITerraformStateFileResourceParser<R> {

    R parse(TerraformStateFileDto stateFileDto);
}

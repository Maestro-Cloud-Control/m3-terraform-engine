package team.syndicate.terraform.engine.management.interfaces.service;

import team.syndicate.terraform.engine.management.interfaces.model.ITerraformEngineTemplateInfo;
import team.syndicate.terraform.engine.management.model.TerraformTemplateLockInfo;

import java.util.Date;

public interface ITerraformEngineTemplateLockService {

    boolean lockTemplate(ITerraformEngineTemplateInfo template, String lockDescription,
                         Date expiration, String requester);

    boolean unlockTemplate(ITerraformEngineTemplateInfo template, String lockDescription, String requester);

    boolean prolongTemplateLock(ITerraformEngineTemplateInfo template, String lockDescription,
                                Date expiration, String requester);

    TerraformTemplateLockInfo getTemplateLock(ITerraformEngineTemplateInfo template);

    void deleteTemplateLock(ITerraformEngineTemplateInfo template);
}

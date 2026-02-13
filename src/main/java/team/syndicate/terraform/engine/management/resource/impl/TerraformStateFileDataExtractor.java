package team.syndicate.terraform.engine.management.resource.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import team.syndicate.terraform.engine.management.interfaces.service.ITerraformStateFileResourceParser;
import team.syndicate.terraform.engine.management.model.TerraformStateFileDto;
import team.syndicate.terraform.engine.management.resource.ITerraformStateFileDataExtractor;
import team.syndicate.terraform.engine.terraform.integration.TerraformPipeLineContext;
import team.syndicate.terraform.engine.terraform.integration.manager.ITerraformFileManager;
import team.syndicate.terraform.engine.terraform.util.Utils;
import team.syndicate.terraform.engine.utils.JsonUtils;

import java.io.IOException;
import java.io.InputStream;

@Service
public class TerraformStateFileDataExtractor implements ITerraformStateFileDataExtractor {

    private final ITerraformFileManager fileManager;

    @Autowired
    public TerraformStateFileDataExtractor(ITerraformFileManager fileManager) {
        this.fileManager = fileManager;
    }

    @Override
    public <R> R extract(final TerraformPipeLineContext context,
                         final ITerraformStateFileResourceParser<R> resourceParser) {
        try (InputStream stream = fileManager.readExecutionFile(context, Utils.STATE_FILE)) {
            final TerraformStateFileDto stateFileDto = JsonUtils.parseJson(stream, TerraformStateFileDto.class);
            return resourceParser.parse(stateFileDto);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}

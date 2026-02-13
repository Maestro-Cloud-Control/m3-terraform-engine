package team.syndicate.terraform.engine.terraform.command;

import team.syndicate.terraform.engine.terraform.util.Utils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public enum VarExtractorCommand implements IConsoleCommand {

    EXTRACT_VARS(Collections.singletonList(
            CommandParameter.param("version", "hcl2")
    )),
    EXTRACT_PROVIDERS(Arrays.asList(
            CommandParameter.param("version", "hcl2"),
            CommandParameter.flag("provider")
    ));

    private final List<CommandParameter> params;

    VarExtractorCommand(List<CommandParameter> params) {
        this.params = params;
    }

    @Override
    public List<String> getCommandTokens(boolean acceptOptional) {
        final List<String> tokens = new ArrayList<>();
        tokens.add("varXtractor");
        params.forEach(param -> {
            tokens.add("-" + param.getName());
            final String value = param.getValue();
            if (Utils.isNotBlank(value)) {
                tokens.add(value);
            }
        });
        return tokens;
    }

    @Override
    public String getName() {
        return name();
    }
}

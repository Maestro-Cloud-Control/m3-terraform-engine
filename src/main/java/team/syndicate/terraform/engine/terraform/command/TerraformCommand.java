package team.syndicate.terraform.engine.terraform.command;

import team.syndicate.terraform.engine.terraform.util.Utils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public enum TerraformCommand implements IConsoleCommand {
    INIT("init", Arrays.asList(
            CommandParameter.param("input", "false"),
            CommandParameter.flag("no-color")
    )),
    VALIDATE("validate", Collections.singletonList(
            CommandParameter.flag("no-color")
    )),
    PLAN("plan", Arrays.asList(
            CommandParameter.param("input", "false"),
            CommandParameter.flag("no-color"),
            CommandParameter.param("out", Utils.PLAN_FILE),
            CommandParameter.optional("var-file", Utils.VAR_FILE)
    )),
    PLAN_DESTROY("plan", Arrays.asList(
            CommandParameter.flag("destroy"),
            CommandParameter.param("out", Utils.PLAN_DESTROY_FILE),
            CommandParameter.param("input", "false"),
            CommandParameter.flag("no-color"),
            CommandParameter.optional("var-file", Utils.VAR_FILE)
    )),
    APPLY("apply", Arrays.asList(
            CommandParameter.flag("no-color"),
            CommandParameter.value(Utils.PLAN_FILE)
    )),
    SHOW("show", Collections.singletonList(
            CommandParameter.flag("no-color")
    )),
    OUTPUT("output", Arrays.asList(
            CommandParameter.flag("no-color"),
            CommandParameter.flag("json")
    )),
    DESTROY("apply", Arrays.asList(
            CommandParameter.flag("auto-approve"),
            CommandParameter.flag("no-color"),
            CommandParameter.value(Utils.PLAN_DESTROY_FILE)
    ));

    private final String commandName;
    private final List<CommandParameter> params;

    TerraformCommand(String commandName, List<CommandParameter> params) {
        this.commandName = commandName;
        this.params = params;
    }

    @Override
    public List<String> getCommandTokens(boolean acceptOptional) {
        List<String> commandTokens = new ArrayList<>();
        commandTokens.add("terraform");
        commandTokens.add(commandName);

        params.stream()
                .filter(parameter -> acceptOptional || !parameter.isOptional())
                .map(this::convertToToken)
                .forEach(commandTokens::add);
        return commandTokens;
    }

    private String convertToToken(final CommandParameter parameter) {
        final String name = parameter.getName();
        final String value = parameter.getValue();
        final StringBuilder builder = new StringBuilder();
        if (Utils.isNotBlank(name)) {
            builder.append("-").append(name);
            if (Utils.isNotBlank(value)) {
                builder.append("=");
            }
        }
        if (Utils.isNotBlank(value)) {
            builder.append(value);
        }
        return builder.toString();
    }

    @Override
    public String getName() {
        return name();
    }
}

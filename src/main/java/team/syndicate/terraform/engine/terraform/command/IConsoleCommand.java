package team.syndicate.terraform.engine.terraform.command;

import java.util.List;

public interface IConsoleCommand {

    List<String> getCommandTokens(boolean acceptOptional);

    String getName();
}

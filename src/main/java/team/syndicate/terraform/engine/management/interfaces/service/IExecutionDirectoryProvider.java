package team.syndicate.terraform.engine.management.interfaces.service;

import java.util.Optional;

public interface IExecutionDirectoryProvider {

    Optional<String> getBaseExecutionDirectory();
}

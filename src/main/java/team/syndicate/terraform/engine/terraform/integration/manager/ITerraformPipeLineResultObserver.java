package team.syndicate.terraform.engine.terraform.integration.manager;

import team.syndicate.terraform.engine.terraform.integration.TerraformPipeLineContext;

@FunctionalInterface
public interface ITerraformPipeLineResultObserver {

    void onPipeLineFinished(TerraformPipeLineContext pipeLineContext, PipeLineStatus status);

    enum PipeLineStatus {
        SUCCESS, FAILURE, ERROR
    }
}

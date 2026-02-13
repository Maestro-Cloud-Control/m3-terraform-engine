package team.syndicate.terraform.engine.terraform.executor.task.provider;

import team.syndicate.terraform.engine.terraform.executor.task.ITerraformTaskExecutor;
import team.syndicate.terraform.engine.terraform.executor.task.impl.ApplyTaskExecutor;
import team.syndicate.terraform.engine.terraform.executor.task.impl.DestroyTaskExecutor;
import team.syndicate.terraform.engine.terraform.executor.task.impl.PlanTaskExecutor;
import team.syndicate.terraform.engine.terraform.executor.task.impl.ValidateTaskExecutor;
import team.syndicate.terraform.engine.terraform.integration.task.TerraformTask;
import team.syndicate.terraform.engine.utils.CollectionUtils;

import java.util.HashMap;
import java.util.Map;

public class TerraformTaskExecutorProvider { // todo make it singleton

    private final Map<String, ITerraformTaskExecutor<?>> executors = new HashMap<>();

    public TerraformTaskExecutorProvider(TerraformTaskExecutorProviderConfiguration configuration,
                                         Map<String, ITerraformTaskExecutor<?>> externalExecutors) {

        executors.put(TerraformTask.VALIDATE.name(), new ValidateTaskExecutor(configuration));
        executors.put(TerraformTask.PLAN.name(), new PlanTaskExecutor(configuration));
        executors.put(TerraformTask.APPLY.name(), new ApplyTaskExecutor(configuration));
        executors.put(TerraformTask.DESTROY.name(), new DestroyTaskExecutor(configuration));
        if (CollectionUtils.isNotEmpty(externalExecutors)) {
            executors.putAll(externalExecutors);
        }
    }

    public ITerraformTaskExecutor<?> provideExecutor(String task) {
        return executors.get(task);
    }
}

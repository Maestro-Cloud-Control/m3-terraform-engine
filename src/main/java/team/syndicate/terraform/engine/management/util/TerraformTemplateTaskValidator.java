package team.syndicate.terraform.engine.management.util;

import team.syndicate.terraform.engine.management.exception.ConcurrentActionException;
import team.syndicate.terraform.engine.management.exception.LockedTemplateException;
import team.syndicate.terraform.engine.management.exception.ManagementException;
import team.syndicate.terraform.engine.management.interfaces.model.ITerraformEngineTemplateInfo;
import team.syndicate.terraform.engine.management.model.TerraformTemplateLockInfo;
import team.syndicate.terraform.engine.terraform.integration.model.ITerraformStackInfo;
import team.syndicate.terraform.engine.terraform.integration.model.TemplateStatus;
import team.syndicate.terraform.engine.terraform.integration.task.TerraformTask;
import team.syndicate.terraform.engine.utils.CollectionUtils;

import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Queue;
import java.util.Set;

public final class TerraformTemplateTaskValidator {

    private static final String LOCKED_TEMPLATE_ERROR_MESSAGE = "The %s template is locked by %s";
    private static final String MULTI_STACK_ERROR_MESSAGE = "Multi-stack terraform template '%s' is under %s action(s). " +
            "%s action is prohibited for multi-stack templates under any of the %s action(s)";
    private static final String SINGLE_STACK_ERROR_MESSAGE = "Single-stack terraform template '%s' is under %s action. " +
            "Please wait for the current task to complete";
    private static final String TASK_NOT_ALLOWED_FOR_STATUS_MESSAGE = "%s action is not allowed when template status is '%s'";
    private static final String QUEUED_TASK_PRESENT_ERROR = "%s is queued for execution for terraform template '%s'. " +
            "Please wait for it to finish.";
    private static final Map<TerraformTask, Set<TerraformTask>> PROHIBITED_CONCURRENT_TASKS = Map.of(
            TerraformTask.VALIDATE, Set.of(TerraformTask.VALIDATE, TerraformTask.PLAN, TerraformTask.APPLY),
            TerraformTask.PLAN, Set.of(TerraformTask.VALIDATE, TerraformTask.PLAN),
            TerraformTask.APPLY, Collections.singleton(TerraformTask.VALIDATE)
    );

    private TerraformTemplateTaskValidator() {
        throw new UnsupportedOperationException("Class is not designed for an instantiation");
    }

    public static void assertTaskAllowed(final ITerraformEngineTemplateInfo template,
                                         final TerraformTemplateLockInfo lock, final String requester,
                                         final TerraformTask task) {
        assertTaskAllowed(template, lock, requester, task, false);
    }

    public static void assertTaskAllowed(final ITerraformEngineTemplateInfo template,
                                         final TerraformTemplateLockInfo lock, final String requester,
                                         final TerraformTask task, final boolean ignoreQueuedTasksCheck) {
        checkLockStatus(template, lock, requester);
        checkConflictWithInProgressTasks(template, task);
        if (!ignoreQueuedTasksCheck) {
            checkAlreadyQueuedTasks(template);
        }
        validateStatus(template.getStatus(), task);
    }

    public static void assertTaskAllowed(final ITerraformEngineTemplateInfo template,
                                         final TerraformTemplateLockInfo lock, final String requester,
                                         final ITerraformStackInfo stack, final TerraformTask task) {
        checkLockStatus(template, lock, requester);
        checkConflictWithInProgressTasks(template, task);
        checkAlreadyQueuedTasks(template);
        validateStatus(stack.getStatus(), task);
    }

    private static void checkLockStatus(final ITerraformEngineTemplateInfo template,
                                        final TerraformTemplateLockInfo lock, final String requester) {
        if (!isTemplateLocked(lock)) {
            return;
        }
        if (!Objects.equals(requester, lock.getRequester())) {
            throw new LockedTemplateException(String.format(LOCKED_TEMPLATE_ERROR_MESSAGE, template.getName(), lock.getRequester()));
        }
    }

    public static boolean isTemplateLocked(final TerraformTemplateLockInfo lock) {
        return Optional.ofNullable(lock)
                .filter(TerraformTemplateLockInfo::isSealed)
                .map(TerraformTemplateLockInfo::getExpiration)
                .map(date -> date.after(new Date()))
                .orElse(false);
    }

    private static void checkConflictWithInProgressTasks(final ITerraformEngineTemplateInfo template, final TerraformTask task) {
        final String templateName = template.getName();
        final Set<TerraformTask> tasksInProgress = new HashSet<>(template.getTasksInProgress().values());
        if (CollectionUtils.isEmpty(tasksInProgress)) {
            return;
        }

        if (!template.isMultiStack()) {
            // parallel actions are not allowed for single-stack templates to keep templates' statuses straight
            final String message = String.format(SINGLE_STACK_ERROR_MESSAGE, templateName, tasksInProgress);
            throw new ConcurrentActionException(message);
        }

        final Set<TerraformTask> prohibitedConcurrentTasks = PROHIBITED_CONCURRENT_TASKS.get(task);
        if (CollectionUtils.isEmpty(prohibitedConcurrentTasks)) {
            return;
        }
        final boolean actionAllowed = Collections.disjoint(tasksInProgress, prohibitedConcurrentTasks);
        if (!actionAllowed) {
            final String message = String.format(MULTI_STACK_ERROR_MESSAGE, templateName, tasksInProgress, task, prohibitedConcurrentTasks);
            throw new ConcurrentActionException(message);
        }
    }

    private static void checkAlreadyQueuedTasks(final ITerraformEngineTemplateInfo template) {
        final Queue<String> autoTaskQueue = template.getAutoTaskQueue();
        if (!autoTaskQueue.isEmpty()) {
            final String queuedTask = autoTaskQueue.peek();
            final String message = String.format(QUEUED_TASK_PRESENT_ERROR, queuedTask, template.getName());
            throw new ConcurrentActionException(message);
        }
    }

    private static void validateStatus(final TemplateStatus status, final TerraformTask task) {
        if (!task.isStatusAllowed(status)) {
            final String message = String.format(TASK_NOT_ALLOWED_FOR_STATUS_MESSAGE, task, status);
            throw new ManagementException(message);
        }
    }
}

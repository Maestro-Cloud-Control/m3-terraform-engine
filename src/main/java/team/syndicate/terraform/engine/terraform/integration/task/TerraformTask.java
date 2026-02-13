package team.syndicate.terraform.engine.terraform.integration.task;

import team.syndicate.terraform.engine.terraform.integration.model.TemplateStatus;
import team.syndicate.terraform.engine.terraform.util.Utils;

import java.util.Arrays;
import java.util.Collection;
import java.util.Optional;
import java.util.Set;

public enum TerraformTask {
    VALIDATE(TemplateStatus.getNonTransitionalStatuses()),
    PLAN(Set.of(TemplateStatus.VALID,
            TemplateStatus.CREATED,
            TemplateStatus.PARTIALLY_CREATED,
            TemplateStatus.DESTROYED,
            TemplateStatus.FAILED_TO_DESTROY,
            TemplateStatus.FAILED_TO_CREATE,
            TemplateStatus.FAILED_TO_PLAN,
            TemplateStatus.PLANNED,
            TemplateStatus.APPROVAL_FAILED,
            TemplateStatus.APPROVAL_REJECTED,
            TemplateStatus.PRICE_QUOTA_EXCEEDED)),
    APPLY(Set.of(TemplateStatus.VALID,
            TemplateStatus.CREATED,
            TemplateStatus.PARTIALLY_CREATED,
            TemplateStatus.DESTROYED,
            TemplateStatus.FAILED_TO_DESTROY,
            TemplateStatus.FAILED_TO_CREATE,
            TemplateStatus.PLANNED,
            TemplateStatus.FAILED_TO_PLAN,
            TemplateStatus.PRICE_QUOTA_EXCEEDED)),
    DESTROY(Set.of(TemplateStatus.VALID,
            TemplateStatus.INVALID,
            TemplateStatus.CREATED,
            TemplateStatus.PARTIALLY_CREATED,
            TemplateStatus.FAILED_TO_CREATE,
            TemplateStatus.FAILED_TO_DESTROY,
            TemplateStatus.PLANNED,
            TemplateStatus.FAILED_TO_PLAN,
            TemplateStatus.APPROVAL_FAILED,
            TemplateStatus.APPROVAL_REJECTED,
            TemplateStatus.PRICE_QUOTA_EXCEEDED,
            TemplateStatus.FAILED_TO_VALIDATE,
            TemplateStatus.CORRUPTED));

    private final Collection<TemplateStatus> allowedStatuses;

    TerraformTask(Collection<TemplateStatus> allowedStatuses) {
        this.allowedStatuses = allowedStatuses;
    }

    public boolean isStatusAllowed(final TemplateStatus templateStatus) {
        return allowedStatuses.contains(templateStatus);
    }

    public static Optional<TerraformTask> fromName(final String name) {
        if (Utils.isBlank(name)) {
            return Optional.empty();
        }

        return Arrays.stream(values())
                .filter(task -> task.name().equals(name))
                .findFirst();
    }
}

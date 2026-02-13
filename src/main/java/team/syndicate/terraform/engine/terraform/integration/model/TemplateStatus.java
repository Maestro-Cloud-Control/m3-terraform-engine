package team.syndicate.terraform.engine.terraform.integration.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import team.syndicate.terraform.engine.utils.StringUtils;

import java.util.Arrays;
import java.util.Collection;
import java.util.Set;
import java.util.stream.Collectors;

public enum TemplateStatus {
    PENDING_VALIDATION(true),
    VALIDATING(true),
    FAILED_TO_VALIDATE,
    VALID,
    INVALID,

    PENDING_PLANNING(true),
    PLANNING(true),
    FAILED_TO_PLAN,
    PLANNED,

    PENDING_APPROVAL(true),
    APPROVAL_FAILED,
    APPROVAL_REJECTED,
    PRICE_QUOTA_EXCEEDED,

    PENDING_CREATION(true),
    STACK_CREATING(true),
    CREATED,
    FAILED_TO_CREATE,
    PARTIALLY_CREATED,

    PENDING_DESTROY(true),
    STACK_DESTROYING(true),
    DESTROYED,
    FAILED_TO_DESTROY,

    CORRUPTED;

    private static final Set<TemplateStatus> NON_TRANSITIONAL_STATES = Arrays.stream(values())
            .filter(templateStatus -> !templateStatus.transitional)
            .collect(Collectors.toUnmodifiableSet());

    private static final Collection<TemplateStatus> ALLOWED_STATUSES_FOR_PAAS_REGISTRATION = Set.of(VALID, PLANNED, CREATED, DESTROYED);

    private final boolean transitional;

    TemplateStatus() {
        this(false);
    }

    TemplateStatus(boolean transitional) {
        this.transitional = transitional;
    }

    public static Collection<TemplateStatus> getNonTransitionalStatuses() {
        return NON_TRANSITIONAL_STATES;
    }

    public boolean isTransitional() {
        return transitional;
    }

    public boolean isPaasRegistrationAllowed() {
        return ALLOWED_STATUSES_FOR_PAAS_REGISTRATION.contains(this);
    }

    @JsonCreator
    public static TemplateStatus forValue(final String value) {
        if (StringUtils.isBlank(value)) {
            return null;
        }
        return TemplateStatus.valueOf(value);
    }
}

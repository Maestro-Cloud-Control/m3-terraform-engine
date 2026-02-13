package team.syndicate.terraform.engine.management.model.internal;

import team.syndicate.terraform.engine.utils.StringUtils;

import java.util.stream.Stream;

public enum WebHookAction {

    NONE(true),
    AUTO_PLAN(false),
    AUTO_APPLY(false);

    private final boolean availableForMultiStack;

    WebHookAction(boolean availableForMultiStack) {
        this.availableForMultiStack = availableForMultiStack;
    }

    public static WebHookAction fromValue(final String actionName) {
        if (StringUtils.isBlank(actionName)) {
            return NONE;
        }

        return Stream.of(values())
                .filter(webHookAction -> webHookAction.name().equalsIgnoreCase(actionName))
                .findFirst()
                .orElse(NONE);
    }

    public boolean isAvailableForMultiStack() {
        return availableForMultiStack;
    }
}

package team.syndicate.terraform.engine.management.webhook.processor.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import team.syndicate.terraform.engine.management.model.internal.WebHookAction;
import team.syndicate.terraform.engine.management.webhook.processor.ITerraformWebhookProcessor;
import team.syndicate.terraform.engine.management.webhook.processor.ITerraformWebhookProcessorProvider;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class TerraformWebhookProcessorProvider implements ITerraformWebhookProcessorProvider {

    private final Map<WebHookAction, ITerraformWebhookProcessor> webhookProcessors;

    @Autowired
    public TerraformWebhookProcessorProvider(List<ITerraformWebhookProcessor> webhookProcessors) {
        this.webhookProcessors = webhookProcessors.stream()
                .collect(Collectors.collectingAndThen(
                        Collectors.toMap(ITerraformWebhookProcessor::getWebhookAction, Function.identity()),
                        Collections::unmodifiableMap));
    }

    @Override
    public ITerraformWebhookProcessor provide(WebHookAction webHookAction) {
        return Optional.ofNullable(webhookProcessors.get(webHookAction))
                .orElseThrow(() -> new IllegalStateException(String.format("Processor for webhook action %s not found", webHookAction)));
    }
}

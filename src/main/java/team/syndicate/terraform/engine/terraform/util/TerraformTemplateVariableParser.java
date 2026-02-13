package team.syndicate.terraform.engine.terraform.util;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import team.syndicate.terraform.engine.terraform.integration.model.TerraformTemplateVariable;
import team.syndicate.terraform.engine.terraform.integration.model.TerraformVariableType;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

public final class TerraformTemplateVariableParser {

    private TerraformTemplateVariableParser() {
        throw new UnsupportedOperationException("Class is not designed for an instantiation");
    }

    public static Map<String, TerraformTemplateVariable> parseVariableExtractionOutput(final Path outputFilePath) {
        VariablesOutput variablesOutput = JsonUtils.parseJson(outputFilePath.toFile(), new TypeReference<>() {});
        Map<String, Variable> rawVariables = variablesOutput.getVariables();
        if (Utils.isEmpty(rawVariables)) {
            return Collections.emptyMap();
        }

        return rawVariables.entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, entry -> convertToVariable(entry.getKey(), entry.getValue())));
    }

    private static TerraformTemplateVariable convertToVariable(final String variableName, final Variable rawVariable) {
        return new TerraformTemplateVariable()
                .withName(variableName)
                .withType(rawVariable.type)
                .withDefaultValue(rawVariable.defaultValue)
                .withDescription(rawVariable.description)
                .withSensitive(rawVariable.sensitive);
    }

    private static class VariablesOutput {
        @JsonProperty("variable")
        private Map<String, Variable> variables;

        public Map<String, Variable> getVariables() {
            return variables;
        }
    }

    @JsonDeserialize(using = VariableDeserializer.class)
    private static class Variable {
        private final TerraformVariableType type;
        private final Object defaultValue;
        private final String description;
        private final boolean sensitive;

        private Variable(TerraformVariableType type, Object defaultValue, String description, boolean sensitive) {
            this.type = type;
            this.defaultValue = defaultValue;
            this.description = description;
            this.sensitive = sensitive;
        }
    }

    private static class VariableDeserializer extends JsonDeserializer<Variable> {

        @Override
        public Variable deserialize(JsonParser jsonParser, DeserializationContext deserializationContext)
                throws IOException {
            final JsonNode node = jsonParser.getCodec().readTree(jsonParser);
            final JsonNode descriptionNode = node.get("description");
            final JsonNode sensitiveNode = node.get("sensitive");
            final JsonNode defaultValueNode = node.get("default");
            final JsonNode typeNode = node.get("type");

            final String description = Optional.ofNullable(descriptionNode).map(JsonNode::asText).orElse("");
            final boolean sensitive = Optional.ofNullable(sensitiveNode).map(JsonNode::asBoolean).orElse(false);
            final Object defaultValue = Optional.ofNullable(defaultValueNode)
                    .map(JsonNode::toString)
                    .map(value -> JsonUtils.parseJson(value, new TypeReference<>() {}))
                    .orElse(null);
            final TerraformVariableType type = Optional.ofNullable(typeNode).map(JsonNode::asText).map(TerraformVariableType::fromTypeName)
                    .orElse(Optional.ofNullable(defaultValueNode).map(TerraformVariableType::fromNode)
                            .orElse(TerraformVariableType.STRING));
            return new Variable(type, defaultValue, description, sensitive);
        }
    }
}

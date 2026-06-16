package team.syndicate.terraform.engine.management.interfaces.model;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import team.syndicate.terraform.engine.terraform.integration.ContextExtensionTypeRegistry;
import team.syndicate.terraform.engine.terraform.integration.IContextExtension;
import team.syndicate.terraform.engine.terraform.integration.MetadataContextExtension;
import team.syndicate.terraform.engine.terraform.integration.SystemContextExtension;

import java.io.IOException;

public class ContextExtensionDeserializer extends JsonDeserializer<IContextExtension> {

    @Override
    public IContextExtension deserialize(JsonParser jsonParser, DeserializationContext deserializationContext) throws IOException {
        ObjectMapper mapper = (ObjectMapper) jsonParser.getCodec();
        JsonNode node = mapper.readTree(jsonParser);

        if (node.has("name")) {
            String name = node.get("name").asText();
            Class<? extends IContextExtension> clazz = ContextExtensionTypeRegistry.getType(name);
            if (clazz != null) {
                return mapper.treeToValue(node, clazz);
            }
        }

        if (node.has("basePath")) {
            return mapper.treeToValue(node, SystemContextExtension.class);
        }

        // default to MetadataContextExtension for backward compatibility
        return mapper.treeToValue(node, MetadataContextExtension.class);
    }
}

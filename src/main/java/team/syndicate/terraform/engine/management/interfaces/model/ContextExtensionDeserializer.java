package team.syndicate.terraform.engine.management.interfaces.model;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import team.syndicate.terraform.engine.terraform.integration.IContextExtension;
import team.syndicate.terraform.engine.terraform.integration.MetadataContextExtension;

import java.io.IOException;

public class ContextExtensionDeserializer extends JsonDeserializer<IContextExtension> {

    @Override
    public IContextExtension deserialize(JsonParser jsonParser, DeserializationContext deserializationContext) throws IOException {
        return jsonParser.getCodec().readValue(jsonParser, MetadataContextExtension.class);
    }
}

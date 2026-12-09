package no.entur.mummu.serializers;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;
import org.entur.netex2.model.PublicCodeStructure;

import java.io.IOException;

/**
 * Writes a {@link PublicCodeStructure} as {@code {"type", "value"}}, for the properties
 * that were already objects in NeTEx 1.x.
 */
public class PublicCodeObjectSerializer extends JsonSerializer<PublicCodeStructure> {

    @Override
    public void serialize(PublicCodeStructure publicCode, JsonGenerator gen, SerializerProvider serializers) throws IOException {
        gen.writeStartObject();
        if (publicCode.getType() != null && !publicCode.getType().isEmpty()) {
            gen.writeStringField("type", publicCode.getType());
        }
        if (publicCode.getValue() != null && !publicCode.getValue().isEmpty()) {
            gen.writeStringField("value", publicCode.getValue());
        }
        gen.writeEndObject();
    }
}

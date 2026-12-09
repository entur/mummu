package no.entur.mummu.serializers;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;
import jakarta.xml.bind.JAXBElement;

import java.io.IOException;
import java.util.List;

/**
 * Writes every item of a list as {@code {"type", "value"}}, for the lists whose items
 * were all wrapped in a {@link JAXBElement} in NeTEx 1.x.
 */
public class JAXBElementWrappingSerializer extends JsonSerializer<List<Object>> {

    @Override
    public void serialize(List<Object> items, JsonGenerator gen, SerializerProvider serializers) throws IOException {
        gen.writeStartArray();
        for (Object item : items) {
            if (item instanceof JAXBElement<?>) {
                serializers.defaultSerializeValue(item, gen);
            } else {
                gen.writeStartObject();
                gen.writeStringField("type", item.getClass().getSimpleName());
                gen.writeFieldName("value");
                serializers.defaultSerializeValue(item, gen);
                gen.writeEndObject();
            }
        }
        gen.writeEndArray();
    }

    @Override
    public boolean isEmpty(SerializerProvider provider, List<Object> items) {
        return items == null || items.isEmpty();
    }
}

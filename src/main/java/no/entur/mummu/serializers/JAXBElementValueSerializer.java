package no.entur.mummu.serializers;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;
import jakarta.xml.bind.JAXBElement;

import java.io.IOException;

/** Writes the value of a {@link JAXBElement} without the {@code {"type", "value"}} wrapper. */
public class JAXBElementValueSerializer extends JsonSerializer<JAXBElement<?>> {

    @Override
    public void serialize(JAXBElement<?> element, JsonGenerator gen, SerializerProvider serializers) throws IOException {
        serializers.defaultSerializeValue(element.getValue(), gen);
    }

    @Override
    public boolean isEmpty(SerializerProvider provider, JAXBElement<?> element) {
        return element == null || element.getValue() == null;
    }
}

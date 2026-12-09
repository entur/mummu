package no.entur.mummu.serializers;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;
import org.entur.netex2.model.PublicCodeStructure;

import java.io.IOException;

/**
 * Writes a {@link PublicCodeStructure} as a plain string, as in NeTEx 1.x where public codes were strings.
 * An empty code is reported as empty so that the property is omitted.
 */
public class PublicCodeSerializer extends JsonSerializer<PublicCodeStructure> {

    @Override
    public void serialize(PublicCodeStructure publicCode, JsonGenerator gen, SerializerProvider serializers) throws IOException {
        gen.writeString(publicCode.getValue());
    }

    @Override
    public boolean isEmpty(SerializerProvider provider, PublicCodeStructure publicCode) {
        return publicCode == null || publicCode.getValue() == null || publicCode.getValue().isEmpty();
    }
}

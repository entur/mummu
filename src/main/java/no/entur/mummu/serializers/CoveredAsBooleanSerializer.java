package no.entur.mummu.serializers;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;
import org.entur.netex2.model.CoveredEnumeration;

import java.io.IOException;

/**
 * Writes {@code TRUE} and {@code FALSE} as booleans, for the fields that were booleans in NeTEx 1.x.
 * The values introduced by NeTEx 2.0 are written as enum names.
 */
public class CoveredAsBooleanSerializer extends JsonSerializer<CoveredEnumeration> {

    @Override
    public void serialize(CoveredEnumeration covered, JsonGenerator gen, SerializerProvider serializers) throws IOException {
        switch (covered) {
            case TRUE -> gen.writeBoolean(true);
            case FALSE -> gen.writeBoolean(false);
            default -> gen.writeString(covered.name());
        }
    }
}

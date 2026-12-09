package no.entur.mummu.serializers;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;

import java.io.IOException;
import java.util.HexFormat;

/**
 * Writes a hexadecimal string as Base64, for the fields that were byte arrays in NeTEx 1.x.
 * A value that is not hexadecimal is written unchanged.
 */
public class HexAsBinarySerializer extends JsonSerializer<String> {

    @Override
    public void serialize(String hex, JsonGenerator gen, SerializerProvider serializers) throws IOException {
        byte[] bytes;
        try {
            bytes = HexFormat.of().parseHex(hex);
        } catch (IllegalArgumentException e) {
            gen.writeString(hex);
            return;
        }
        gen.writeBinary(bytes);
    }

    @Override
    public boolean isEmpty(SerializerProvider provider, String hex) {
        return hex == null || hex.isEmpty();
    }
}

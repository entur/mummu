package no.entur.mummu.serializers;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;
import jakarta.xml.bind.JAXBElement;
import org.entur.netex2.model.MultilingualString;
import org.entur.netex2.model.TextType;

import java.io.IOException;
import java.io.Serializable;
import java.util.List;

/**
 * Writes a {@link MultilingualString} in the NeTEx 1.x JSON shape
 * {@code {"lang", "textIdType", "value"}}, omitting empty members.
 * <p>
 * NeTEx 2.0 also allows {@code <Text>} children instead of inline text; the first one is then used.
 */
public class MultilingualStringSerializer extends JsonSerializer<MultilingualString> {

    @Override
    public void serialize(MultilingualString multilingualString, JsonGenerator gen, SerializerProvider serializers) throws IOException {
        // getContent() may initialize an empty list on the shared entity; harmless, it marshals to nothing in XML
        List<Serializable> content = multilingualString.getContent();
        TextType text = firstText(content);

        String lang = multilingualString.getLang();
        String textIdType = multilingualString.getTextIdType();
        String value;
        if (text == null) {
            value = inlineText(content);
        } else {
            value = text.getValue();
            lang = isEmpty(lang) ? text.getLang() : lang;
            textIdType = isEmpty(textIdType) ? text.getTextIdType() : textIdType;
        }

        gen.writeStartObject();
        writeIfNotEmpty(gen, "lang", lang);
        writeIfNotEmpty(gen, "textIdType", textIdType);
        writeIfNotEmpty(gen, "value", value);
        gen.writeEndObject();
    }

    private static TextType firstText(List<Serializable> content) {
        for (Serializable item : content) {
            Object candidate = item instanceof JAXBElement<?> element ? element.getValue() : item;
            if (candidate instanceof TextType text) {
                return text;
            }
        }
        return null;
    }

    private static String inlineText(List<Serializable> content) {
        StringBuilder text = new StringBuilder();
        for (Serializable item : content) {
            if (item instanceof String string) {
                text.append(string);
            }
        }
        // The 1.x value was an xsd:normalizedString
        return text.toString().replace('\n', ' ').replace('\r', ' ').replace('\t', ' ');
    }

    private static void writeIfNotEmpty(JsonGenerator gen, String name, String value) throws IOException {
        if (!isEmpty(value)) {
            gen.writeStringField(name, value);
        }
    }

    private static boolean isEmpty(String value) {
        return value == null || value.isEmpty();
    }
}

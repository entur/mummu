package no.entur.mummu.config;

import org.entur.netex2.model.AllPublicTransportModesEnumeration;
import org.springframework.format.Formatter;

import java.text.ParseException;
import java.util.Locale;

public class StringToAllPublicTransportModesEnumeration implements Formatter<AllPublicTransportModesEnumeration> {

    @Override
    public AllPublicTransportModesEnumeration parse(String text, Locale locale) throws ParseException {
        try {
            return AllPublicTransportModesEnumeration.fromValue(text);
        } catch(IllegalArgumentException e) {
            return AllPublicTransportModesEnumeration.valueOf(text);
        }
    }

    @Override
    public String print(AllPublicTransportModesEnumeration object, Locale locale) {
        return object.value();
    }
}

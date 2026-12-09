package no.entur.mummu.config;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.entur.netex2.model.AllPublicTransportModesEnumeration;

import java.text.ParseException;
import java.util.Locale;

class StringToAllPublicTransportModesEnumerationTest {

    @Test
    void testParse() throws ParseException {
        var formatter = new StringToAllPublicTransportModesEnumeration();
        Assertions.assertEquals(AllPublicTransportModesEnumeration.RAIL, formatter.parse("rail", Locale.getDefault()));
        Assertions.assertEquals(AllPublicTransportModesEnumeration.RAIL, formatter.parse("RAIL", Locale.getDefault()));
        Assertions.assertEquals(AllPublicTransportModesEnumeration.SNOW_AND_ICE, formatter.parse("snowAndIce", Locale.getDefault()));
        Assertions.assertEquals(AllPublicTransportModesEnumeration.SNOW_AND_ICE, formatter.parse("SNOW_AND_ICE", Locale.getDefault()));
    }

    @Test
    void testPrint() {
        var formatter = new StringToAllPublicTransportModesEnumeration();
        Assertions.assertEquals("rail", formatter.print(AllPublicTransportModesEnumeration.RAIL, Locale.getDefault()));
        Assertions.assertEquals("snowAndIce", formatter.print(AllPublicTransportModesEnumeration.SNOW_AND_ICE, Locale.getDefault()));
    }
}

package no.entur.mummu.config;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.entur.netex2.model.StopTypeEnumeration;
import org.entur.netex2.model.AllPublicTransportModesEnumeration;

import java.text.ParseException;
import java.util.Locale;

class StringToStopTypeEnumerationTest {

    @Test
    void testParse() throws ParseException {
        var formatter = new StringToStopTypeEnumeration();
        Assertions.assertEquals(StopTypeEnumeration.BUS_STATION, formatter.parse("busStation", Locale.getDefault()));
        Assertions.assertEquals(StopTypeEnumeration.BUS_STATION, formatter.parse("BUS_STATION", Locale.getDefault()));
        Assertions.assertEquals(StopTypeEnumeration.AIRPORT, formatter.parse("airport", Locale.getDefault()));
        Assertions.assertEquals(StopTypeEnumeration.AIRPORT, formatter.parse("AIRPORT", Locale.getDefault()));
    }

    @Test
    void testPrint() {
        var formatter = new StringToStopTypeEnumeration();
        Assertions.assertEquals("busStation", formatter.print(StopTypeEnumeration.BUS_STATION, Locale.getDefault()));
        Assertions.assertEquals("airport", formatter.print(StopTypeEnumeration.AIRPORT, Locale.getDefault()));
    }
}

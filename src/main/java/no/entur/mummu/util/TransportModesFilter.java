package no.entur.mummu.util;

import org.entur.netex2.model.StopPlace;
import org.entur.netex2.model.AllPublicTransportModesEnumeration;

import java.util.List;
import java.util.function.Predicate;

public class TransportModesFilter implements Predicate<StopPlace> {
    private final List<AllPublicTransportModesEnumeration> transportModes;

    public TransportModesFilter(List<AllPublicTransportModesEnumeration> transportModes) {
        this.transportModes = transportModes;
    }

    @Override
    public boolean test(StopPlace stopPlace) {
        if (transportModes == null) {
            return true;
        }
        if (stopPlace.getTransportMode() == null) {
            return false;
        }
        return transportModes.stream()
                .anyMatch(mode -> mode.value().equals(stopPlace.getTransportMode().value()));
    }
}

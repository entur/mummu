package no.entur.mummu.util;

import org.entur.netex2.model.StopPlace;
import org.entur.netex2.model.StopTypeEnumeration;

import java.util.List;
import java.util.function.Predicate;

public class StopPlaceTypesFilter implements Predicate<StopPlace> {
    private final List<StopTypeEnumeration> stopTypes;

    public StopPlaceTypesFilter(List<StopTypeEnumeration> stopStypes) {
        this.stopTypes = stopStypes;
    }

    @Override
    public boolean test(StopPlace stopPlace) {
        return stopTypes == null || stopTypes.contains(stopPlace.getStopPlaceType());
    }
}

package no.entur.mummu.serializers;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import jakarta.xml.bind.JAXBElement;
import org.entur.netex2.model.CoveredEnumeration;
import org.entur.netex2.model.ParkingAreaRefStructure;
import org.entur.netex2.model.PublicCodeStructure;
import org.entur.netex2.model.StopPlaceRefStructure;
import org.entur.netex2.model.ZoneRefStructure;

import java.util.List;

public class NetexJsonMixins {

    public abstract static class QuaysRelStructureMixin {
        @JsonSerialize(using = JAXBElementUnwrappingSerializer.class)
        @JsonProperty("quayRefOrQuay")
        public abstract List<JAXBElement<?>> getQuayRefOrQuay();
    }

    @SuppressWarnings("rawtypes")
    public abstract static class TariffZoneRefsRelStructureMixin {
        @JsonSerialize(using = JAXBElementUnwrappingSerializer.class)
        @JsonProperty("tariffZoneRef")
        public abstract List getTariffZoneRef();
    }

    public abstract static class ParkingAreasRelStructureMixin {
        @JsonSerialize(using = JAXBElementUnwrappingSerializer.class)
        @JsonProperty("parkingAreaRefOrParkingArea")
        public abstract List<JAXBElement<?>> getParkingAreaRefOrParkingArea();
    }

    public abstract static class StopPlaceRefsRelStructureMixin {
        @JsonSerialize(using = JAXBElementUnwrappingSerializer.class)
        @JsonProperty("stopPlaceRef")
        public abstract List<JAXBElement<? extends StopPlaceRefStructure>> getStopPlaceRef();
    }

    public abstract static class ParkingAreaRefsRelStructureMixin {
        @JsonSerialize(using = JAXBElementUnwrappingSerializer.class)
        @JsonProperty("parkingAreaRef")
        public abstract List<JAXBElement<? extends ParkingAreaRefStructure>> getParkingAreaRef();
    }

    // The mixins below keep the JSON written with the NeTEx 1.x model where the 2.0 model differs.

    public abstract static class GroupMembershipRefsRelStructureMixin {
        @JsonProperty("groupOfPointsRef_")
        protected List<JAXBElement<?>> groupOfPointsRef;
    }

    public abstract static class SitePathLinksRelStructureMixin {
        @JsonProperty("pathLinkRefOrSitePathLink")
        protected List<Object> sitePathLinkRefOrSitePathLink;
    }

    /** Path junctions were a plain list of objects, named after its two item types, in NeTEx 1.x. */
    public abstract static class SitePathJunctionsRelStructureMixin {
        @JsonSerialize(using = JAXBElementUnwrappingSerializer.class)
        @JsonProperty("pathJunctionRefOrPathJunction")
        protected List<JAXBElement<?>> genericPathJunctionRefOrSitePathJunctionOrPathJunction;
    }

    public abstract static class ValidityConditionsRelStructureMixin {
        @JsonProperty("validityConditionRefOrValidBetweenOrValidityCondition_")
        protected List<Object> validityConditionRefOrValidBetweenOrValidityCondition;
    }

    /** The parking reference was not wrapped in a JAXBElement in NeTEx 1.x. */
    public abstract static class ParkingRefMixin {
        @JsonSerialize(using = JAXBElementValueSerializer.class)
        @JsonProperty("parkingRef")
        protected JAXBElement<?> parkingRef;
    }

    /** The covered flag of a cycle storage was a boolean in NeTEx 1.x. */
    public abstract static class CycleStorageEquipmentVersionStructureMixin {
        @JsonSerialize(using = CoveredAsBooleanSerializer.class)
        @JsonProperty("covered")
        protected CoveredEnumeration covered;
    }

    /** OtherPlaceEquipment items were wrapped in a JAXBElement in NeTEx 1.x. */
    public abstract static class ExplicitEquipmentsRelStructureMixin {
        @JsonSerialize(using = JAXBElementWrappingSerializer.class)
        @JsonProperty("installedEquipmentRefOrInstalledEquipmentOrLocalServiceRef")
        protected List<Object> installedEquipmentRefOrInstalledEquipmentOrLocalServiceRef;
    }

    public abstract static class SeatingEquipmentVersionStructureMixin {
        @JsonProperty("armrest")
        protected Boolean armRest;
    }

    /** The background colour was a byte array, written as Base64, in NeTEx 1.x. */
    public abstract static class PrintPresentationStructureMixin {
        @JsonSerialize(using = HexAsBinarySerializer.class)
        @JsonProperty("backgroundColour")
        protected String backgroundColour;
    }

    /** For the public codes that were already objects in NeTEx 1.x: scheduled stop points, their views and equipments. */
    public abstract static class PublicCodeObjectMixin {
        @JsonSerialize(using = PublicCodeObjectSerializer.class)
        @JsonProperty("publicCode")
        protected PublicCodeStructure publicCode;
    }
}

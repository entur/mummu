package no.entur.mummu.serializers;

import com.fasterxml.jackson.databind.ObjectMapper;
import no.entur.mummu.services.NetexEntitiesIndexLoader;
import org.entur.netex2.model.CoveredEnumeration;
import org.entur.netex2.model.CycleStorageEquipment;
import org.entur.netex2.model.ExplicitEquipments_RelStructure;
import org.entur.netex2.model.GroupMembershipRefs_RelStructure;
import org.entur.netex2.model.GroupOfStopPlacesRefStructure;
import org.entur.netex2.model.MultilingualString;
import org.entur.netex2.model.ObjectFactory;
import org.entur.netex2.model.OtherPlaceEquipment;
import org.entur.netex2.model.Parking;
import org.entur.netex2.model.ParkingCapacity;
import org.entur.netex2.model.ParkingProperties;
import org.entur.netex2.model.ParkingRefStructure;
import org.entur.netex2.model.PathJunction;
import org.entur.netex2.model.SitePathJunctionRefStructure;
import org.entur.netex2.model.SitePathJunctions_RelStructure;
import org.entur.netex2.model.SitePathLinkRefStructure;
import org.entur.netex2.model.PrintPresentationStructure;
import org.entur.netex2.model.PublicCodeStructure;
import org.entur.netex2.model.Quay;
import org.entur.netex2.model.ScheduledStopPoint;
import org.entur.netex2.model.SeatingEquipment;
import org.entur.netex2.model.ShelterEquipment;
import org.entur.netex2.model.SitePathLinks_RelStructure;
import org.entur.netex2.model.StopPlace;
import org.entur.netex2.model.TextType;
import org.entur.netex2.model.ValidBetween;
import org.entur.netex2.model.ValidityConditions_RelStructure;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The JSON written with the NeTEx 2.0 model must keep the shape it had with the 1.x model. */
class NetexJsonCompatibilityTest {

    private static final ObjectFactory FACTORY = new ObjectFactory();

    private static ObjectMapper objectMapper;

    @BeforeAll
    static void setup() throws Exception {
        NetexEntitiesIndexLoader loader =
                new NetexEntitiesIndexLoader("src/test/resources/IntegrationTestFixture.xml.zip");
        objectMapper = new NetexJsonObjectMapper(new CustomSerializers(new MummuSerializerContext(loader))).get();
    }

    private static String json(Object value) throws Exception {
        return objectMapper.writeValueAsString(value);
    }

    private static TextType text(String value, String lang) {
        return new TextType().withValue(value).withLang(lang);
    }

    @Test
    void inlineNameIsWrittenAsValueAndLang() throws Exception {
        var name = new MultilingualString().withContent("Oslo S").withLang("no");
        assertEquals("{\"lang\":\"no\",\"value\":\"Oslo S\"}", json(name));
    }

    @Test
    void inlineNameIsWhitespaceNormalized() throws Exception {
        var name = new MultilingualString().withContent(" Oslo\n\tS ");
        assertEquals("{\"value\":\" Oslo  S \"}", json(name));
    }

    @Test
    void emptyNameKeepsOnlyItsLang() throws Exception {
        assertEquals("{\"lang\":\"nor\"}", json(new MultilingualString().withLang("nor")));
        assertEquals("{}", json(new MultilingualString()));
    }

    @Test
    void firstTextChildIsUsedWhenThereIsNoInlineText() throws Exception {
        var name = new MultilingualString().withContent(
                "\n  ",
                FACTORY.createMultilingualStringText(text("Oslo S", "no")),
                "\n  ",
                FACTORY.createMultilingualStringText(text("Oslo Central", "en")),
                "\n"
        );
        assertEquals("{\"lang\":\"no\",\"value\":\"Oslo S\"}", json(name));
    }

    @Test
    void ownLangWinsOverTheTextChildLang() throws Exception {
        var name = new MultilingualString()
                .withContent(FACTORY.createMultilingualStringText(text("Oslo S", "nb")))
                .withLang("no");
        assertEquals("{\"lang\":\"no\",\"value\":\"Oslo S\"}", json(name));
    }

    @Test
    void publicCodeIsWrittenAsString() throws Exception {
        var quay = new Quay().withPublicCode(new PublicCodeStructure().withValue("2").withType("platform"));
        assertEquals("{\"publicCode\":\"2\"}", json(quay));

        var stopPlace = new StopPlace().withPublicCode(new PublicCodeStructure().withValue("OSL"));
        assertEquals("{\"publicCode\":\"OSL\"}", json(stopPlace));
    }

    @Test
    void emptyPublicCodeIsOmitted() throws Exception {
        assertEquals("{}", json(new Quay().withPublicCode(new PublicCodeStructure())));
        assertEquals("{}", json(new Quay().withPublicCode(new PublicCodeStructure().withValue(""))));
    }

    @Test
    void parkingRefIsNotWrapped() throws Exception {
        var parkingRef = FACTORY.createParkingRef(new ParkingRefStructure().withRef("NSR:Parking:1"));
        assertEquals("{\"parkingRef\":{\"ref\":\"NSR:Parking:1\"}}", json(new ParkingProperties().withParkingRef(parkingRef)));
        assertEquals("{\"parkingRef\":{\"ref\":\"NSR:Parking:1\"}}", json(new ParkingCapacity().withParkingRef(parkingRef)));
        assertEquals("{}", json(new ParkingCapacity().withParkingRef(FACTORY.createParkingRef(null))));
    }

    @Test
    void otherPlaceEquipmentIsWrappedLikeTheOtherUnlocalisedEquipments() throws Exception {
        var equipments = new ExplicitEquipments_RelStructure()
                .withInstalledEquipmentRefOrInstalledEquipmentOrLocalServiceRef(
                        new OtherPlaceEquipment().withId("1"),
                        FACTORY.createSeatingEquipment(new SeatingEquipment().withArmRest(true)));
        assertEquals("{\"installedEquipmentRefOrInstalledEquipmentOrLocalServiceRef\":["
                + "{\"type\":\"OtherPlaceEquipment\",\"value\":{\"id\":\"1\"}},"
                + "{\"type\":\"SeatingEquipment\",\"value\":{\"armrest\":true}}]}", json(equipments));
        assertEquals("{}", json(new ExplicitEquipments_RelStructure()));
    }

    @Test
    void printedBackgroundColourIsWrittenAsBase64() throws Exception {
        assertEquals("{\"backgroundColour\":\"AP8A\",\"colour\":\"FF0000\"}",
                json(new PrintPresentationStructure().withBackgroundColour("00FF00").withColour("FF0000")));
        assertEquals("{}", json(new PrintPresentationStructure().withBackgroundColour("")));
        assertEquals("{\"backgroundColour\":\"green\"}",
                json(new PrintPresentationStructure().withBackgroundColour("green")));
    }

    @Test
    void cycleStorageCoveredStaysABoolean() throws Exception {
        assertEquals("{\"covered\":true}", json(new CycleStorageEquipment().withCovered(CoveredEnumeration.TRUE)));
        assertEquals("{\"covered\":false}", json(new CycleStorageEquipment().withCovered(CoveredEnumeration.FALSE)));
        assertEquals("{\"covered\":\"INDOORS\"}", json(new CycleStorageEquipment().withCovered(CoveredEnumeration.INDOORS)));
    }

    @Test
    void pathJunctionsKeepTheirOldNameAndAreNotWrapped() throws Exception {
        var pathJunctions = new SitePathJunctions_RelStructure()
                .withGenericPathJunctionRefOrSitePathJunctionOrPathJunction(
                        FACTORY.createPathJunction(new PathJunction().withId("NSR:PathJunction:1").withVersion("1")),
                        FACTORY.createPathJunctionRef(new SitePathJunctionRefStructure().withRef("NSR:PathJunction:2")));
        String expected = "{\"pathJunctions\":{\"pathJunctionRefOrPathJunction\":"
                + "[{\"id\":\"NSR:PathJunction:1\",\"version\":\"1\"},{\"ref\":\"NSR:PathJunction:2\"}]}}";
        assertEquals(expected, json(new StopPlace().withPathJunctions(pathJunctions)));
        assertEquals(expected, json(new Parking().withPathJunctions(pathJunctions)));
    }

    @Test
    void renamedFieldsKeepTheirOldName() throws Exception {
        var pathLinks = new SitePathLinks_RelStructure()
                .withSitePathLinkRefOrSitePathLink(new SitePathLinkRefStructure().withRef("NSR:PathLink:1"));
        assertEquals("{\"pathLinkRefOrSitePathLink\":[{\"ref\":\"NSR:PathLink:1\"}]}", json(pathLinks));

        var validityConditions = new ValidityConditions_RelStructure()
                .withValidityConditionRefOrValidBetweenOrValidityCondition(new ValidBetween());
        assertEquals("{\"validityConditionRefOrValidBetweenOrValidityCondition_\":[{}]}", json(validityConditions));

        var groupMemberships = new GroupMembershipRefs_RelStructure()
                .withGroupOfPointsRef(FACTORY.createGroupOfStopPlacesRef(new GroupOfStopPlacesRefStructure().withRef("NSR:GroupOfStopPlaces:1")));
        assertEquals("{\"groupOfPointsRef_\":[{\"type\":\"GroupOfStopPlacesRef\",\"value\":{\"ref\":\"NSR:GroupOfStopPlaces:1\"}}]}",
                json(groupMemberships));
    }

    @Test
    void scheduledStopPointAndEquipmentPublicCodeStayObjects() throws Exception {
        var scheduledStopPoint = new ScheduledStopPoint()
                .withPublicCode(new PublicCodeStructure().withValue("A1").withType("gate"));
        assertEquals("{\"publicCode\":{\"type\":\"gate\",\"value\":\"A1\"}}", json(scheduledStopPoint));

        var equipment = new ShelterEquipment().withPublicCode(new PublicCodeStructure().withValue("E1"));
        assertEquals("{\"publicCode\":{\"value\":\"E1\"}}", json(equipment));

        scheduledStopPoint.setPublicCode(new PublicCodeStructure());
        assertEquals("{\"publicCode\":{}}", json(scheduledStopPoint));
    }
}

package no.entur.mummu;

import com.atlassian.oai.validator.OpenApiInteractionValidator;
import com.atlassian.oai.validator.report.LevelResolver;
import com.atlassian.oai.validator.report.ValidationReport;
import jakarta.xml.bind.JAXBElement;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import org.entur.netex2.model.ScheduledStopPoint;
import org.entur.netex2.model.StopPlace;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

import jakarta.xml.bind.JAXBContext;
import jakarta.xml.bind.Unmarshaller;
import java.io.ByteArrayInputStream;

import static com.atlassian.oai.validator.mockmvc.OpenApiValidationMatchers.openApi;
import static org.hamcrest.core.StringStartsWith.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ActiveProfiles("test")
@SpringBootTest(classes = MummuApplication.class)
@AutoConfigureMockMvc
class RestResourceIntegrationTest {

    private static OpenApiInteractionValidator validator;

    @BeforeAll
    static void setupValidator() throws Exception {
        var specJson = Files.readString(Path.of("src/main/resources/public/openapi.json"));
        validator = OpenApiInteractionValidator
                .createForInlineApiSpecification(specJson)
                .withLevelResolver(
                        LevelResolver.create()
                                .withLevel("validation.schema.additionalProperties",
                                        ValidationReport.Level.IGNORE)
                                .withLevel("validation.request.parameter.schema.invalidJson",
                                        ValidationReport.Level.IGNORE)
                                .build()
                )
                .build();
    }

    @Autowired
    private MockMvc mvc;

    @Autowired
    private no.entur.mummu.services.NetexEntitiesIndexLoader netexEntitiesIndexLoader;

    @Test
    void testGetGroupsOfStopPlaces() throws Exception {

        mvc.perform(get("/groups-of-stop-places"))
                .andExpect(status().isOk())
                .andExpect(content()
                        .contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.[*]").isNotEmpty())
                .andExpect(openApi().isValid(validator));
    }

    @Test
    void testGetGroupOfStopPlacesById() throws Exception {
        mvc.perform(get("/groups-of-stop-places/NSR:GroupOfStopPlaces:1"))
                .andExpect(status().isOk())
                .andExpect(content()
                        .contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.name.value").value("Oslo"))
                .andExpect(openApi().isValid(validator));
    }

    @Test
    void testGetStopPlaces() throws Exception {
        mvc.perform(get("/stop-places"))
                .andExpect(status().isOk())
                .andExpect(content()
                        .contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.[*]").isNotEmpty())
                .andExpect(openApi().isValid(validator));
    }

    @Test
    void testGetStopPlaceChildren() throws Exception {
        mvc.perform(get("/stop-places/NSR:StopPlace:59687/children"))
                .andExpect(status().isOk())
                .andExpect(content()
                        .contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.[*]").isNotEmpty())
                .andExpect(openApi().isValid(validator));
    }

    @Test
    void testGetFilterStopPlaces() throws Exception {
        mvc.perform(get("/stop-places?stopPlaceTypes=ONSTREET_TRAM&topographicPlaceIds=KVE:TopographicPlace:03"))
                .andExpect(status().isOk())
                .andExpect(content()
                        .contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.[0].topographicPlaceRef.ref").value(startsWith("KVE:TopographicPlace:03")))
                .andExpect(openApi().isValid(validator));
    }

    @Test
    void testGetStopPlaceById() throws Exception {
        mvc.perform(get("/stop-places/NSR:StopPlace:4004"))
                .andExpect(status().isOk())
                .andExpect(content()
                    .contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.name.value").value("Jernbanetorget"))
                .andExpect(openApi().isValid(validator));
    }

    @Test
    void testGetStopPlaceByIdAllVersions() throws Exception {
        mvc.perform(get("/stop-places/NSR:StopPlace:4004/versions"))
                .andExpect(status().isOk())
                .andExpect(content()
                        .contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.[*]").isNotEmpty())
                .andExpect(openApi().isValid(validator));
    }

    @Test
    void testGetStopPlaceByIdAndVersion() throws Exception {
        mvc.perform(get("/stop-places/NSR:StopPlace:4004/versions/71"))
                .andExpect(status().isOk())
                .andExpect(content()
                        .contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.version").value("71"))
                .andExpect(openApi().isValid(validator));
    }

    @Test
    void testGetParkingsByStopPlaceId() throws Exception {
        mvc.perform(get("/stop-places/NSR:StopPlace:5543/parkings"))
                .andExpect(status().isOk())
                .andExpect(content()
                    .contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.[0].id").value("NSR:Parking:1"))
                .andExpect(openApi().isValid(validator));
    }

    @Test
    void testGetParkingsWithUnknownStopPlaceIdGivesNotFound() throws Exception {
        mvc.perform(get("/stop-places/NSR:StopPlace:2/parkings")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound());
    }

    @Test
    void testGetParkingsWithStopPlaceWithoutParkingsGivesEmptyList() throws Exception {
        mvc.perform(get("/stop-places/NSR:StopPlace:4004/parkings"))
                .andExpect(status().isOk())
                .andExpect(content()
                    .contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.[*]").isEmpty())
                .andExpect(openApi().isValid(validator));
    }

    @Test
    void testGetQuays() throws Exception {
        mvc.perform(get("/quays"))
                .andExpect(status().isOk())
                .andExpect(content()
                        .contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.[*]").isNotEmpty())
                .andExpect(jsonPath("$[?(@.publicCode == 'C')]").isNotEmpty())
                .andExpect(jsonPath("$[?(@.publicCode == '')]").isEmpty())
                .andExpect(openApi().isValid(validator));
    }

    @Test
    void testGetQuayById() throws Exception {
        mvc.perform(get("/quays/NSR:Quay:7209"))
                .andExpect(status().isOk())
                .andExpect(content()
                        .contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.privateCode.value").value("11"))
                .andExpect(openApi().isValid(validator));
    }

    @Test
    void testGetStopPlaceByQuayId() throws Exception {
        mvc.perform(get("/quays/NSR:Quay:7209/stop-place"))
                .andExpect(status().isOk())
                .andExpect(content()
                        .contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value("NSR:StopPlace:4004"))
                .andExpect(openApi().isValid(validator));
    }

    @Test
    void testGetQuayByIdAllVersions() throws Exception {
        mvc.perform(get("/quays/NSR:Quay:7209/versions"))
                .andExpect(status().isOk())
                .andExpect(content()
                        .contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.[*]").isNotEmpty())
                .andExpect(openApi().isValid(validator));
    }

    @Test
    void testGetQuayByIdAndVersion() throws Exception {
        mvc.perform(get("/quays/NSR:Quay:7209/versions/71"))
                .andExpect(status().isOk())
                .andExpect(content()
                        .contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.version").value("71"))
                .andExpect(openApi().isValid(validator));
    }

    @Test
    void testGetParkings() throws Exception {
        mvc.perform(get("/parkings"))
                .andExpect(status().isOk())
                .andExpect(content()
                        .contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.[*]").isNotEmpty())
                .andExpect(openApi().isValid(validator));
    }

    @Test
    void testGetParkingById() throws Exception {
        mvc.perform(get("/parkings/NSR:Parking:1"))
                .andExpect(status().isOk())
                .andExpect(content()
                        .contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.name.value").value("Drammen"))
                .andExpect(openApi().isValid(validator));
    }

    @Test
    void testGetTopographicPlaces() throws Exception {
        mvc.perform(get("/topographic-places"))
                .andExpect(status().isOk())
                .andExpect(content()
                        .contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.[*]").isNotEmpty())
                .andExpect(openApi().isValid(validator));
    }

    @Test
    void testGetTopographicPlaceById() throws Exception {
        mvc.perform(get("/topographic-places/KVE:TopographicPlace:0301"))
                .andExpect(status().isOk())
                .andExpect(content()
                .contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.countryRef.ref").value("NO"))
                .andExpect(openApi().isValid(validator));
    }

    @Test
    void getTariffZonesByIds() throws Exception {
        mvc.perform(get("/tariff-zones?ids=ATB:TariffZone:13"))
                .andExpect(status().isOk())
                .andExpect(content()
                        .contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.[*]").isNotEmpty())
                .andExpect(openApi().isValid(validator));
    }

    @Test
    void testGetTariffZoneById() throws Exception {
        mvc.perform(get("/tariff-zones/ATB:TariffZone:13"))
                .andExpect(status().isOk())
                .andExpect(content()
                        .contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.name.value").value("E2"))
                .andExpect(openApi().isValid(validator));
    }

    @Test
    void testGetGroupsOfTariffZones() throws Exception {
        mvc.perform(get("/groups-of-tariff-zones"))
                .andExpect(status().isOk())
                .andExpect(content()
                        .contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.[*]").isNotEmpty())
                .andExpect(openApi().isValid(validator));
    }

    @Test
    void testGetGroupOfTariffZoneById() throws Exception {
        mvc.perform(get("/groups-of-tariff-zones/NOR:GroupOfTariffZones:1"))
                .andExpect(status().isOk())
                .andExpect(content()
                        .contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.members.tariffZoneRef[0].ref").value("NOR:FareZone:77"))
                .andExpect(openApi().isValid(validator));
    }

    @Test
    void testGetFareZones() throws Exception {
        mvc.perform(get("/fare-zones"))
                .andExpect(status().isOk())
                .andExpect(content()
                        .contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.[*]").isNotEmpty())
                .andExpect(openApi().isValid(validator));
    }

    @Test
    void testGetFareZoneById() throws Exception {
        mvc.perform(get("/fare-zones/BRA:FareZone:22"))
                .andExpect(status().isOk())
                .andExpect(content()
                        .contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.name.value").value("Drammen"))
                .andExpect(openApi().isValid(validator));
    }

    @Test
    void testGetUnknownStopPlaceReturnsNotFound() throws Exception {
        mvc.perform(get("/stop-places/FOO:StopPlace:1234"))
                .andExpect(status().isNotFound());
    }

    @Test
    void testGetUnknownStopPlaceReturnsErrorResponse() throws Exception {
        mvc.perform(get("/stop-places/FOO:StopPlace:1234"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.errorCode").value("RESOURCE_NOT_FOUND"))
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void testGetUnknownQuayReturnsErrorResponse() throws Exception {
        mvc.perform(get("/quays/FOO:Quay:9999"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.errorCode").value("RESOURCE_NOT_FOUND"))
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void testGetUnknownGroupOfStopPlacesReturnsErrorResponse() throws Exception {
        mvc.perform(get("/groups-of-stop-places/FOO:GroupOfStopPlaces:9999"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.errorCode").value("RESOURCE_NOT_FOUND"))
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void testGetUnknownTopographicPlaceReturnsErrorResponse() throws Exception {
        mvc.perform(get("/topographic-places/FOO:TopographicPlace:9999"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.errorCode").value("RESOURCE_NOT_FOUND"))
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void testGetUnknownTariffZoneReturnsErrorResponse() throws Exception {
        mvc.perform(get("/tariff-zones/FOO:TariffZone:9999"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.errorCode").value("RESOURCE_NOT_FOUND"))
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void testGetUnknownParkingReturnsErrorResponse() throws Exception {
        mvc.perform(get("/parkings/FOO:Parking:9999"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.errorCode").value("RESOURCE_NOT_FOUND"))
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void testInvalidParameterTypeReturnsErrorResponse() throws Exception {
        mvc.perform(get("/stop-places?count=invalid"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.errorCode").value("INVALID_PARAMETER"))
                .andExpect(jsonPath("$.message").exists())
                .andExpect(jsonPath("$.details.parameter").value("count"))
                .andExpect(jsonPath("$.details.providedValue").value("invalid"));
    }

    @Test
    void testInvalidSkipParameterReturnsErrorResponse() throws Exception {
        mvc.perform(get("/stop-places?skip=notanumber"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.errorCode").value("INVALID_PARAMETER"))
                .andExpect(jsonPath("$.message").exists())
                .andExpect(jsonPath("$.details.parameter").value("skip"));
    }

    @Test
    void testXMLOutputCanBeMarshalled() throws Exception {
        ResultActions resultActions = mvc.perform(get("/stop-places/NSR:StopPlace:4004")
                .accept(MediaType.APPLICATION_XML))
                .andExpect(status().isOk());
        MvcResult mvcResult = resultActions.andReturn();
        String contentAsString = mvcResult.getResponse().getContentAsString();
        Unmarshaller unmarshaller = JAXBContext
                .newInstance(StopPlace.class)
                .createUnmarshaller();
        JAXBElement<StopPlace> stopPlace = (JAXBElement<StopPlace>) unmarshaller.unmarshal(new ByteArrayInputStream(contentAsString.getBytes()));
        Assertions.assertEquals("NSR:StopPlace:4004", stopPlace.getValue().getId());
    }

    @Test
    void testGetScheduledStopPointForStopPlace() throws Exception {
        mvc.perform(get("/stop-places/NSR:StopPlace:4004/scheduled-stop-points"))
                .andExpect(status().isOk())
                .andExpect(content()
                        .contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$[0].name.value").value("Jernbanetorget"))
                .andExpect(openApi().isValid(validator));
    }

    @Test
    void testGetScheduledStopPoints() throws Exception {
        mvc.perform(get("/scheduled-stop-points"))
                .andExpect(status().isOk())
                .andExpect(content()
                        .contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$[0].name.value").value("Jernbanetorget"))
                .andExpect(openApi().isValid(validator));
    }

    @Test
    void testGetScheduledStopPointById() throws Exception {
        mvc.perform(get("/scheduled-stop-points/NSR:ScheduledStopPoint:S4004"))
                .andExpect(status().isOk())
                .andExpect(content()
                        .contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.name.value").value("Jernbanetorget"))
                .andExpect(openApi().isValid(validator));
    }

    @Test
    void testJsonSerializationDoesNotMutateSharedModel() throws Exception {
        // The index holds a single shared Parking instance. The NeTEx model's collection
        // getters lazy-initialise (null -> new ArrayList<>()). If Jackson serialized via
        // those getters it would permanently mutate the shared object, and a later XML
        // response would then marshal the empty lists as empty elements (invalid NeTEx).
        // cardsAccepted is absent from the fixture, so the field must stay null across a
        // JSON request - proving JSON serialization uses field access and does not mutate.
        var parking = netexEntitiesIndexLoader.getNetexEntitiesIndex()
                .getParkingIndex().getLatestVersion("NSR:Parking:1");
        var field = org.entur.netex2.model.Parking_VersionStructure.class
                .getDeclaredField("cardsAccepted");
        field.setAccessible(true);
        Assertions.assertNull(field.get(parking), "precondition: cardsAccepted starts null");

        mvc.perform(get("/parkings/NSR:Parking:1").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());

        Assertions.assertNull(field.get(parking),
                "JSON serialization must not lazy-init cardsAccepted on the shared model");
    }

    @Test
    void testJsonRequestDoesNotLeakFabricatedEmptyElementsIntoXml() throws Exception {
        // A JSON request followed by an XML request for the same shared entity must not
        // introduce empty elements that were never in the source data.
        mvc.perform(get("/parkings/NSR:Parking:1").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());

        String xml = mvc.perform(get("/parkings/NSR:Parking:1")
                        .accept(MediaType.APPLICATION_XML))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        // These were never in the source; they must not be fabricated into the XML.
        Assertions.assertFalse(xml.contains("<CardsAccepted"), xml);
        Assertions.assertFalse(xml.contains("<PaymentMethods"), xml);
        Assertions.assertFalse(xml.contains("<CurrenciesAccepted"), xml);
        // Real content is still present.
        Assertions.assertTrue(xml.contains("<ParkingVehicleTypes>pedalCycle</ParkingVehicleTypes>"), xml);
    }

    @Test
    void testGetScheduledStopPointByIdAsXML() throws Exception {
        ResultActions resultActions = mvc.perform(get("/scheduled-stop-points/NSR:ScheduledStopPoint:S4004")
                        .accept(MediaType.APPLICATION_XML))
                .andExpect(status().isOk());
        MvcResult mvcResult = resultActions.andReturn();
        String contentAsString = mvcResult.getResponse().getContentAsString();
        Unmarshaller unmarshaller = JAXBContext
                .newInstance(ScheduledStopPoint.class)
                .createUnmarshaller();
        JAXBElement<ScheduledStopPoint> scheduledStopPoint = (JAXBElement<ScheduledStopPoint>) unmarshaller.unmarshal(new ByteArrayInputStream(contentAsString.getBytes()));
        Assertions.assertEquals("NSR:ScheduledStopPoint:S4004", scheduledStopPoint.getValue().getId());
    }
}

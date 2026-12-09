package no.entur.mummu.config;

import com.fasterxml.jackson.databind.MapperFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import io.swagger.v3.core.converter.ModelConverters;
import io.swagger.v3.core.jackson.ModelResolver;
import io.swagger.v3.core.util.Json;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.parameters.Parameter;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.media.XML;
import io.swagger.v3.oas.models.servers.Server;
import io.swagger.v3.oas.models.tags.Tag;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springdoc.core.properties.SpringDocConfigProperties;
import org.springdoc.core.providers.ObjectMapperProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

@Configuration
public class SwaggerConfiguration {

    static {
        // Configure swagger-core's global JSON mapper for OpenAPI serialization
        // This must be done in a static block to run before any OpenAPI processing
        ObjectMapper globalMapper = Json.mapper();
        globalMapper.configure(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS, true);
        globalMapper.configure(MapperFeature.SORT_PROPERTIES_ALPHABETICALLY, true);
    }

    @Value("${no.entur.mummu.swagger.host.url}")
    private String hostUrl;

    public SwaggerConfiguration() {
        // Configure ObjectMapper with sorted properties for OpenAPI spec generation
        ObjectMapper objectMapper = new ObjectMapper();
        objectMapper.configure(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS, true);
        objectMapper.configure(MapperFeature.SORT_PROPERTIES_ALPHABETICALLY, true);

        // Configure swagger-core's JSON mapper for schema generation
        ModelConverters.getInstance().addConverter(new ModelResolver(objectMapper));
        ModelConverters.getInstance().addConverter(new CustomConverters());
    }

    @Bean
    public OpenAPI customOpenAPI() {
        Server server = new Server();
        server.setUrl(hostUrl);
        return new OpenAPI()
            .servers(List.of(server))
            .info(new Info()
                .title("Stop Place Register")
                .version("1.0.0")
                .description("The Stop Place Register provides access to public transportation infrastructure data across Norway, including stop places, quays, parkings, and related NeTEx entities. This API enables developers to query stop place information with details on location, accessibility features, transport modes, fare zones, and hierarchical relationships. Ideal for journey planning applications, transportation analysis, mobility services, and public transit integrations.")
                .contact(new Contact()
                    .name("Entur API Support")
                    .url("https://developer.entur.org"))
                .extensions(Map.of(
                        "x-entur-metadata", Map.of(
                            "id", "stop-place-v1-read",
                            "audience", "open",
                            "owner", "team-ror"
                ))))
            .tags(List.of(
                new Tag()
                    .name("Stop Places")
                    .description("Query and retrieve stop place information including stations, terminals, bus stops, and ferry ports. Includes filtering by transport mode, location, and other attributes."),
                new Tag()
                    .name("Quays")
                    .description("Access detailed information about quays (platforms, boarding positions) and their relationship to stop places. Query by ID or retrieve version history."),
                new Tag()
                    .name("Scheduled Stop Points")
                    .description("Retrieve scheduled stop points used in route planning and timetables, and their mappings to physical stop places."),
                new Tag()
                    .name("Fare Zones")
                    .description("Access fare zone definitions and boundaries used for ticket pricing calculations. Query by authority or specific zones."),
                new Tag()
                    .name("Parking")
                    .description("Find parking facilities associated with stop places, including capacity, pricing, and accessibility information."),
                new Tag()
                    .name("Geographic Areas")
                    .description("Query topographic places (municipalities, counties, countries) and tariff zones for geographic and administrative boundaries."),
                new Tag()
                    .name("Groupings")
                    .description("Access logical groupings of stop places and fare zones for organizational and operational purposes.")
            ));
    }

    @Bean
    public OpenApiCustomizer countParameterDescriptionCustomizer() {
        String limitInfo = "Supported up to 1000; larger values are best-effort and may be limited or "
            + "rejected — page with skip/count or use the bulk NeTEx export for the full dataset.";
        return openApi -> openApi.getPaths().values().stream()
            .flatMap(pathItem -> pathItem.readOperations().stream())
            .filter(operation -> operation.getParameters() != null)
            .flatMap(operation -> operation.getParameters().stream())
            .filter(parameter -> "count".equals(parameter.getName()))
            .forEach(parameter -> appendLimitInfo(parameter, limitInfo));
    }

    private static void appendLimitInfo(Parameter parameter, String limitInfo) {
        String base = parameter.getDescription() == null ? "" : parameter.getDescription().strip();
        if (base.contains("Supported up to")) {
            return;
        }
        String separator;
        if (base.isEmpty()) {
            separator = "";
        } else if (base.endsWith(".")) {
            separator = " ";
        } else {
            separator = ". ";
        }
        parameter.setDescription(base + separator + limitInfo);
    }

    /**
     * Pins the schemas whose JSON shape is kept as it was with the NeTEx 1.x model,
     * so that the spec matches what the serializers and mixins in
     * {@code no.entur.mummu.serializers} write.
     */
    @Bean
    public OpenApiCustomizer netexModelCompatibilityCustomizer() {
        return openApi -> {
            Map<String, Schema> schemas = openApi.getComponents().getSchemas();
            if (schemas == null) return;

            // Lists of JAXBElement that are serialized unwrapped
            restoreJaxbElementArrayProp(schemas, "TariffZoneRefs_RelStructure",
                    "tariffZoneRef", "TariffZoneRef", "TariffZoneRef");
            restoreJaxbElementArrayProp(schemas, "StopPlaceRefs_RelStructure",
                    "stopPlaceRef", "StopPlaceRefStructure", "StopPlaceRef");
            restoreJaxbElementArrayProp(schemas, "ParkingAreaRefs_RelStructure",
                    "parkingAreaRef", "ParkingAreaRefStructure", "ParkingAreaRef");
            restoreJaxbElementArrayProp(schemas, "ParkingsInFrame_RelStructure",
                    "parking", "Parking", "Parking");
            setItems(schemas, "Quays_RelStructure", "quayRefOrQuay", new Schema<>());
            setItems(schemas, "ParkingAreas_RelStructure", "parkingAreaRefOrParkingArea", new Schema<>());

            // Every item is serialized as {type, value}, see JAXBElementWrappingSerializer
            setItems(schemas, "ExplicitEquipments_RelStructure",
                    "installedEquipmentRefOrInstalledEquipmentOrLocalServiceRef", ref("JAXBElementObject"));

            // Properties that keep their NeTEx 1.x name
            renameProperty(schemas, "GroupMembershipRefs_RelStructure",
                    "groupOfPointsRef", "groupOfPointsRef_");
            renameProperty(schemas, "SitePathJunctions_RelStructure",
                    "genericPathJunctionRefOrSitePathJunctionOrPathJunction", "pathJunctionRefOrPathJunction");
            // ... and is serialized unwrapped
            setItems(schemas, "SitePathJunctions_RelStructure", "pathJunctionRefOrPathJunction", new Schema<>());
            renameProperty(schemas, "SitePathLinks_RelStructure",
                    "sitePathLinkRefOrSitePathLink", "pathLinkRefOrSitePathLink");
            renameProperty(schemas, "ValidityConditions_RelStructure",
                    "validityConditionRefOrValidBetweenOrValidityCondition",
                    "validityConditionRefOrValidBetweenOrValidityCondition_");

            // ParkingProperties.parkingRef is serialized unwrapped
            setProperty(schemas, "ParkingProperties", "parkingRef", ref("ParkingRefStructure"), "ParkingRef");
            schemas.remove("JAXBElementParkingRefStructure");

            // PrintPresentationStructure.backgroundColour is serialized as Base64
            setProperty(schemas, "PrintPresentationStructure", "backgroundColour",
                    new StringSchema().format("byte"), "BackgroundColour");

            // MultilingualString is serialized as {lang, textIdType, value}
            Schema multilingualString = schemas.get("MultilingualString");
            if (multilingualString != null && multilingualString.getProperties() != null) {
                multilingualString.getProperties().remove("content");
                setProperty(schemas, "MultilingualString", "value", new StringSchema(), null);
                schemas.remove("TextType");
            }

            // Public codes are serialized as plain strings ...
            String publicCodeRef = "#/components/schemas/PublicCodeStructure";
            for (String schemaName : schemas.keySet()) {
                Map<String, Schema> props = schemas.get(schemaName).getProperties();
                if (props != null && props.get("publicCode") != null && publicCodeRef.equals(props.get("publicCode").get$ref())) {
                    setProperty(schemas, schemaName, "publicCode", new StringSchema(), "PublicCode");
                }
            }
            schemas.remove("PublicCodeStructure");
            // ... except on ScheduledStopPoint, where it stays an object
            setProperty(schemas, "ScheduledStopPoint", "publicCode", ref("PrivateCodeStructure"), "PublicCode");

            // Enums keep their NeTEx 1.x value set
            for (Schema<?> schema : schemas.values()) {
                if (schema.getProperties() != null) {
                    schema.getProperties().forEach(SwaggerConfiguration::removeNetex2EnumValues);
                }
            }

            // Restore TariffZoneRef schema (removed in new model, still referenced)
            if (!schemas.containsKey("TariffZoneRef")) {
                schemas.put("TariffZoneRef", schemas.getOrDefault("ZoneRefStructure", new Schema<>()));
            }
        };
    }

    /** Enum values added in NeTEx 2.0, by property name. Tiamat does not export them. */
    private static final Map<String, Set<String>> NETEX_2_ENUM_VALUES = Map.of(
            "accessModes", Set.of("WHEELCHAIR", "ANIMAL_RIDE"),
            "covered", Set.of("TRUE", "FALSE"),
            "otherTransportModes", Set.of("ALL", "UNKNOWN", "INTERCITY_RAIL", "URBAN_RAIL", "TAXI", "SELF_DRIVE", "ANY_MODE"),
            "parkingUserTypes", Set.of("WOMEN", "FAMILIES"),
            "quayType", Set.of("RAIL_ISLAND_PLATFORM", "RAIL_PLATFORM_SECTOR", "METRO_ISLAND_PLATFORM",
                    "METRO_ISLAND_PLATFORM_SECTOR", "HANDICAPPED_LEVEL_BOARDING_SECTOR",
                    "BUS_STOP_WITHIN_ROADWAY_BOARDING", "TRAM_STOP_WITHIN_ROADWAY_BOARDING"),
            "railSubmode", Set.of("LARGE_VEHICLE_TRANSPORT_RAIL_SERVICE"),
            "telecabinSubmode", Set.of("PATERNOSTER"),
            "vehicleModes", Set.of("ALL", "UNKNOWN", "INTERCITY_RAIL", "URBAN_RAIL", "TAXI", "SELF_DRIVE", "ANY_MODE")
    );

    @SuppressWarnings("unchecked")
    private static void removeNetex2EnumValues(String propName, Schema<?> prop) {
        Set<String> added = NETEX_2_ENUM_VALUES.get(propName);
        Schema<Object> target = (Schema<Object>) (prop.getItems() != null ? prop.getItems() : prop);
        if (added != null && target.getEnum() != null) {
            target.setEnum(target.getEnum().stream().filter(value -> !added.contains(String.valueOf(value))).toList());
        }
    }

    private static Schema<?> ref(String schemaName) {
        return new Schema<>().$ref("#/components/schemas/" + schemaName);
    }

    private static void restoreJaxbElementArrayProp(Map<String, Schema> schemas,
                                                     String schemaName, String propName,
                                                     String itemsRef, String xmlName) {
        Schema schema = schemas.get(schemaName);
        if (schema != null && schema.getProperties() != null) {
            Map<String, Schema> props = schema.getProperties();
            Schema prop = props.get(propName);
            if (prop != null) {
                prop.setItems(ref(itemsRef));
                prop.xml(new XML().name(xmlName));
                schema.setRequired(List.of(propName));
            }
        }
    }

    private static void setItems(Map<String, Schema> schemas, String schemaName, String propName, Schema<?> items) {
        Schema schema = schemas.get(schemaName);
        if (schema != null && schema.getProperties() != null) {
            Schema prop = (Schema) schema.getProperties().get(propName);
            if (prop != null && prop.getItems() != null) {
                prop.setItems(items);
            }
        }
    }

    private static void renameProperty(Map<String, Schema> schemas, String schemaName,
                                        String oldPropName, String newPropName) {
        Schema schema = schemas.get(schemaName);
        if (schema != null && schema.getProperties() != null && schema.getProperties().containsKey(oldPropName)) {
            Schema prop = (Schema) schema.getProperties().remove(oldPropName);
            setProperty(schemas, schemaName, newPropName, prop, null);
        }
    }

    /** Sets a property, keeping the properties sorted alphabetically. */
    private static void setProperty(Map<String, Schema> schemas, String schemaName,
                                     String propName, Schema<?> prop, String xmlName) {
        Schema schema = schemas.get(schemaName);
        if (schema != null && schema.getProperties() != null) {
            if (xmlName != null) {
                prop.xml(new XML().name(xmlName));
            }
            Map<String, Schema> sorted = new TreeMap<String, Schema>(schema.getProperties());
            sorted.put(propName, prop);
            schema.setProperties(new LinkedHashMap<>(sorted));
        }
    }

    @Bean
    public ObjectMapperProvider springDocObjectMapperProvider() {
        return new ObjectMapperProvider(new SpringDocConfigProperties()) {
            @Override
            public ObjectMapper jsonMapper() {
                ObjectMapper mapper = super.jsonMapper();
                mapper.configure(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS, true);
                mapper.configure(MapperFeature.SORT_PROPERTIES_ALPHABETICALLY, true);
                return mapper;
            }
        };
    }
}

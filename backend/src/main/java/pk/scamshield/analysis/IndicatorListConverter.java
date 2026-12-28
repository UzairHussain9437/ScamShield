package pk.scamshield.analysis;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.util.Arrays;
import java.util.List;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

/**
 * Converts List<IndicatorDto> to/from JSON text for storage in MySQL.
 * Uses Spring Boot 4's Jackson 3 JsonMapper.
 */
@Converter
public class IndicatorListConverter implements AttributeConverter<List<IndicatorDto>, String> {

    private static final ObjectMapper MAPPER = JsonMapper.builder().build();

    @Override
    public String convertToDatabaseColumn(List<IndicatorDto> attribute) {
        if (attribute == null || attribute.isEmpty()) {
            return "[]";
        }
        try {
            return MAPPER.writeValueAsString(attribute);
        } catch (Exception ex) {
            throw new IllegalStateException("Could not serialize analysis indicators.", ex);
        }
    }

    @Override
    public List<IndicatorDto> convertToEntityAttribute(String dbData) {
        if (dbData == null || dbData.isBlank()) {
            return List.of();
        }
        try {
            IndicatorDto[] array = MAPPER.readValue(dbData, IndicatorDto[].class);
            return array == null ? List.of() : Arrays.asList(array);
        } catch (Exception ex) {
            throw new IllegalStateException("Could not deserialize analysis indicators.", ex);
        }
    }
}

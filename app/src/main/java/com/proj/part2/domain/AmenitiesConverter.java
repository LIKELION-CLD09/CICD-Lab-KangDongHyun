package com.proj.part2.domain;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.util.List;

@Converter
public class AmenitiesConverter implements AttributeConverter<List<String>, String> {
    private static final ObjectMapper JSON = new ObjectMapper();

    public String convertToDatabaseColumn(List<String> value) {
        if (value == null) return null;
        try { return JSON.writeValueAsString(value); }
        catch (JsonProcessingException e) { throw new IllegalArgumentException("Invalid amenities", e); }
    }

    public List<String> convertToEntityAttribute(String value) {
        if (value == null) return null;
        try { return JSON.readValue(value, new TypeReference<List<String>>() {}); }
        catch (JsonProcessingException e) { throw new IllegalArgumentException("Invalid stored amenities", e); }
    }
}
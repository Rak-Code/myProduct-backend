package com.ecommerce.project.config;

import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.jsontype.BasicPolymorphicTypeValidator;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.serializer.RedisSerializer;
import org.springframework.data.redis.serializer.SerializationException;

import java.io.IOException;

/**
 * Custom Redis Serializer using Jackson for JSON serialization
 * Handles complex objects, collections, and Java 8 date/time types
 */
@Slf4j
public class CustomRedisSerializer implements RedisSerializer<Object> {

    private final ObjectMapper objectMapper;

    public CustomRedisSerializer() {
        this.objectMapper = createObjectMapper();
    }

    /**
     * Create and configure ObjectMapper for Redis serialization
     */
    private ObjectMapper createObjectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        
        // Register JavaTimeModule for Java 8 date/time support (LocalDateTime, Instant, etc.)
        mapper.registerModule(new JavaTimeModule());
        
        // Disable writing dates as timestamps - use ISO-8601 format instead
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        
        // Enable default typing for polymorphic deserialization
        // This is crucial for deserializing List<ProductResponseDTO> and other generic types
        mapper.activateDefaultTyping(
            BasicPolymorphicTypeValidator.builder()
                .allowIfBaseType(Object.class)
                .build(),
            ObjectMapper.DefaultTyping.NON_FINAL,
            JsonTypeInfo.As.PROPERTY
        );
        
        // Configure to handle empty beans
        mapper.disable(SerializationFeature.FAIL_ON_EMPTY_BEANS);
        
        return mapper;
    }

    /**
     * Serialize object to byte array
     */
    @Override
    public byte[] serialize(Object value) throws SerializationException {
        if (value == null) {
            return new byte[0];
        }
        
        try {
            String json = objectMapper.writeValueAsString(value);
            log.debug("Serializing to Redis: {} bytes", json.length());
            return json.getBytes();
        } catch (JsonProcessingException e) {
            log.error("Error serializing object to Redis: {}", e.getMessage());
            throw new SerializationException("Could not serialize object to JSON", e);
        }
    }

    /**
     * Deserialize byte array to object
     */
    @Override
    public Object deserialize(byte[] bytes) throws SerializationException {
        if (bytes == null || bytes.length == 0) {
            return null;
        }
        
        try {
            String json = new String(bytes);
            log.debug("Deserializing from Redis: {} bytes", bytes.length);
            return objectMapper.readValue(json, Object.class);
        } catch (IOException e) {
            log.error("Error deserializing object from Redis: {}", e.getMessage());
            throw new SerializationException("Could not deserialize JSON to object", e);
        }
    }
}

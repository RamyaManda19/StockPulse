package com.stockpulse.util;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TimeZone;

/**
 * JSON serialization and HTTP response helper powered by Jackson.
 */
public final class JsonUtil {

    private static final ObjectMapper MAPPER = createMapper();

    private JsonUtil() {
    }

    private static ObjectMapper createMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.configure(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS, false);
        mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'");
        dateFormat.setTimeZone(TimeZone.getTimeZone("UTC"));
        mapper.setDateFormat(dateFormat);
        return mapper;
    }

    public static ObjectMapper getMapper() {
        return MAPPER;
    }

    /**
     * Parses the JSON request body into the target class.
     */
    public static <T> T readJson(HttpServletRequest request, Class<T> clazz) throws IOException {
        return MAPPER.readValue(request.getInputStream(), clazz);
    }

    /**
     * Writes an arbitrary object as a JSON response with the given HTTP status code.
     */
    public static void writeJson(HttpServletResponse response, int statusCode, Object payload) throws IOException {
        response.setStatus(statusCode);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        MAPPER.writeValue(response.getWriter(), payload);
    }

    /**
     * Writes a standardized success envelope.
     */
    public static void writeSuccess(HttpServletResponse response, int statusCode, String message, Object data) throws IOException {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("success", true);
        if (message != null) {
            body.put("message", message);
        }
        if (data != null) {
            body.put("data", data);
        }
        writeJson(response, statusCode, body);
    }

    /**
     * Writes a standardized error envelope without leaking internal details.
     */
    public static void writeError(HttpServletResponse response, int statusCode, String message) throws IOException {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("success", false);
        body.put("message", message);
        writeJson(response, statusCode, body);
    }
}

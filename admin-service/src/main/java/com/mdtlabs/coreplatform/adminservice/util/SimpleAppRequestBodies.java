package com.mdtlabs.coreplatform.adminservice.util;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.http.HttpStatus;
import org.springframework.http.InvalidMediaTypeException;
import org.springframework.http.MediaType;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppIntegrationConstants;
import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppSpiceLinkConstants;
import com.mdtlabs.coreplatform.adminservice.exception.SimpleAppIntegrationException;

/**
 * <p>
 * Reading and validating the JSON request bodies of the SimpleApp operator APIs (everything is in the body, never in a custom
 * header). Every refusal is a {@link SimpleAppIntegrationException} with the shared error codes.
 * </p>
 *
 * @author UHIS Team
 * @since Nov 30, 2026
 */
public final class SimpleAppRequestBodies {

    private static final int MAX_ECHOED_NAME_LENGTH = 40;
    private static final int MAX_DIGITS = 18;

    private SimpleAppRequestBodies() {
    }

    /** The raw JSON body, refused when it is not JSON (415) or larger than {@code maxBytes} (413). */
    public static byte[] readJson(HttpServletRequest request, int maxBytes) {
        if (!isJson(request.getContentType())) {
            throw new SimpleAppIntegrationException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, SimpleAppIntegrationConstants.ERR_UNSUPPORTED_MEDIA_TYPE,
                    "The request must be sent as " + MediaType.APPLICATION_JSON_VALUE + " (only JSON is accepted)");
        }
        if (request.getContentLengthLong() > maxBytes) {
            throw tooLarge(maxBytes);
        }
        try {
            byte[] body = request.getInputStream().readNBytes(maxBytes + 1);
            if (body.length > maxBytes) {
                throw tooLarge(maxBytes);
            }
            return body;
        } catch (IOException _) {
            throw invalid("The request body could not be read");
        }
    }

    /** The body as a JSON object whose top-level fields are all in {@code allowedFields}. */
    public static JsonNode parseObject(ObjectMapper objectMapper, byte[] body, Set<String> allowedFields) {
        JsonNode node;
        try {
            node = body == null || body.length == 0 ? null : objectMapper.readTree(body);
        } catch (JacksonException _) {
            throw new SimpleAppIntegrationException(HttpStatus.BAD_REQUEST, SimpleAppIntegrationConstants.ERR_INVALID_JSON,
                    "The request body is not valid JSON");
        }
        if (node == null || !node.isObject()) {
            throw new SimpleAppIntegrationException(HttpStatus.BAD_REQUEST, SimpleAppIntegrationConstants.ERR_NOT_AN_OBJECT,
                    "The request body must be a JSON object");
        }
        List<String> unknown = new ArrayList<>();
        for (Iterator<String> names = node.propertyNames().iterator(); names.hasNext(); ) {
            String name = names.next();
            if (!allowedFields.contains(name)) {
                unknown.add("unknown field '" + clip(name, MAX_ECHOED_NAME_LENGTH) + "'");
            }
        }
        if (!unknown.isEmpty()) {
            throw new SimpleAppIntegrationException(HttpStatus.BAD_REQUEST, SimpleAppIntegrationConstants.ERR_INVALID_REQUEST,
                    "The request is not valid", unknown);
        }
        return node;
    }

    /** {@code partition_id}: the district code (FHIR partition id), a positive JSON number. */
    public static int requirePartition(JsonNode request) {
        JsonNode value = request.get(SimpleAppSpiceLinkConstants.FIELD_PARTITION_ID);
        Long partition = value != null && value.isIntegralNumber() ? positiveLong(value) : null;
        if (partition == null || partition > Integer.MAX_VALUE) {
            throw invalid("Field 'partition_id' is required: the district's code (its FHIR partition id), a positive number");
        }
        return partition.intValue();
    }

    public static String requireText(JsonNode request, String field, int maxLength) {
        JsonNode value = request.get(field);
        String text = value != null && value.isString() ? value.asString().trim() : "";
        if (text.isEmpty() || text.length() > maxLength) {
            throw invalid("Field '" + field + "' is required (1-" + maxLength + " characters)");
        }
        return text;
    }

    public static boolean optionalBoolean(JsonNode request, String field) {
        JsonNode value = request.get(field);
        if (value == null || value.isNull()) {
            return false;
        }
        if (!value.isBoolean()) {
            throw invalid("Field '" + field + "' must be true or false");
        }
        return value.asBoolean();
    }

    public static long requireRunId(String runId) {
        if (runId == null || runId.length() > MAX_DIGITS || !SimpleAppSpiceLinkConstants.DIGITS.matcher(runId).matches()) {
            throw invalid("The run id must be a positive number");
        }
        return Long.parseLong(runId);
    }

    /** A positive whole number given as a JSON number or a string of digits; null otherwise. */
    public static Long positiveLong(JsonNode value) {
        String text = scalar(value);
        if (text == null || text.length() > MAX_DIGITS || !SimpleAppSpiceLinkConstants.DIGITS.matcher(text).matches()) {
            return null;
        }
        long parsed = Long.parseLong(text);
        return parsed > 0 ? parsed : null;
    }

    /** Text of a JSON string or whole number, trimmed; null for absent, JSON null, blank or any other JSON type. */
    public static String scalar(JsonNode value) {
        if (value == null || value.isNull() || !(value.isString() || value.isIntegralNumber())) {
            return null;
        }
        String text = value.asString().trim();
        return text.isEmpty() ? null : text;
    }

    public static String clip(String text, int max) {
        return text == null || text.length() <= max ? text : text.substring(0, max);
    }

    public static SimpleAppIntegrationException invalid(String message) {
        return new SimpleAppIntegrationException(HttpStatus.BAD_REQUEST, SimpleAppIntegrationConstants.ERR_INVALID_REQUEST, message);
    }

    private static boolean isJson(String contentType) {
        if (contentType == null) {
            return false;
        }
        try {
            return MediaType.APPLICATION_JSON.isCompatibleWith(MediaType.parseMediaType(contentType));
        } catch (InvalidMediaTypeException _) {
            return false;
        }
    }

    private static SimpleAppIntegrationException tooLarge(int maxBytes) {
        return new SimpleAppIntegrationException(HttpStatus.CONTENT_TOO_LARGE, SimpleAppIntegrationConstants.ERR_BODY_TOO_LARGE,
                "The request body is larger than " + maxBytes + " bytes");
    }
}

package com.mdtlabs.coreplatform.adminservice.controller;

import java.util.List;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.mdtlabs.coreplatform.adminservice.constants.SimpleAppIntegrationConstants;
import com.mdtlabs.coreplatform.adminservice.exception.SimpleAppIntegrationException;
import com.mdtlabs.coreplatform.adminservice.model.dto.SimpleAppIntegrationErrorResponse;
import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;

/**
 * <p>
 * Turns every refusal of the SimpleApp operator APIs into one error shape. Scoped to
 * {@link SimpleAppDistrictGateController}, {@link SimpleAppSpiceLinkController}, {@link SimpleAppSpiceFacilityController}, {@link SimpleAppBackfillController},
 * {@link SimpleAppFacilityRegistrationController} and {@link SimpleAppOutboxController} and ordered first, so the service-wide handler keeps answering everything else. An
 * unexpected failure answers 500 with a generic message: no exception text is returned to the caller (it could quote request
 * data); the exception itself, with its cause and stack trace, is logged so the failure can be diagnosed.
 * </p>
 *
 * @author UHIS Team
 * @since Nov 20, 2026
 */
@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice(assignableTypes = {SimpleAppDistrictGateController.class, SimpleAppSpiceLinkController.class,
        SimpleAppSpiceFacilityController.class, SimpleAppBackfillController.class, SimpleAppFacilityRegistrationController.class,
        SimpleAppOutboxController.class})
public class SimpleAppIntegrationExceptionHandler {

    @ExceptionHandler(SimpleAppIntegrationException.class)
    public ResponseEntity<SimpleAppIntegrationErrorResponse> handle(SimpleAppIntegrationException e) {
        return respond(e.getStatus(), e.getCode(), e.getMessage(), e.getDetails());
    }

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<SimpleAppIntegrationErrorResponse> handleUnexpected(RuntimeException e) {
        Logger.logError("SimpleApp integration request failed unexpectedly (" + e.getClass().getSimpleName() + ")", e);
        return respond(HttpStatus.INTERNAL_SERVER_ERROR, SimpleAppIntegrationConstants.ERR_INTERNAL, SimpleAppIntegrationConstants.MSG_INTERNAL,
                List.of());
    }

    private static ResponseEntity<SimpleAppIntegrationErrorResponse> respond(HttpStatus status, String code, String message, List<String> details) {
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON)
                .body(SimpleAppIntegrationErrorResponse.of(code, message, details));
    }
}

package com.mdtlabs.coreplatform.adminservice.message;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.MessageValidator;

/**
 * <p>
 * Standardized API response wrapper with consistent field naming.
 * Uses "data" field for all response types (single object or list).
 * </p>
 *
 * @param <T> The type of data being returned
 * @author UHIS Team
 * @since Feb 11, 2026
 */
public class ApiResponse<T> extends ResponseEntity<Object> {

    public ApiResponse(SuccessCode successCode, T data, HttpStatus httpStatus) {
        super(new ResponseBody<>(
                Boolean.TRUE,
                MessageValidator.getInstance().getMessage(
                        Integer.toString(successCode.getKey()), 
                        Constants.SUCCESS
                ),
                data,
                httpStatus.value()
        ), httpStatus);
    }

    public ApiResponse(SuccessCode successCode, T data, Long totalCount, HttpStatus httpStatus) {
        super(new ResponseBody<>(
                Boolean.TRUE,
                MessageValidator.getInstance().getMessage(
                        Integer.toString(successCode.getKey()), 
                        Constants.SUCCESS
                ),
                data,
                totalCount,
                httpStatus.value()
        ), httpStatus);
    }

    public ApiResponse(SuccessCode successCode, HttpStatus httpStatus) {
        super(new ResponseBody<>(
                Boolean.TRUE,
                MessageValidator.getInstance().getMessage(
                        Integer.toString(successCode.getKey()), 
                        Constants.SUCCESS
                ),
                null,
                httpStatus.value()
        ), httpStatus);
    }

    /**
     * Internal response body structure with consistent field naming.
     */
    private static class ResponseBody<T> {
        private final Boolean success;
        private final String message;
        private final T data;
        private final Long totalCount;
        private final Integer statusCode;

        public ResponseBody(Boolean success, String message, T data, Integer statusCode) {
            this(success, message, data, null, statusCode);
        }

        public ResponseBody(Boolean success, String message, T data, Long totalCount, Integer statusCode) {
            this.success = success;
            this.message = message;
            this.data = data;
            this.totalCount = totalCount;
            this.statusCode = statusCode;
        }

        public Boolean getSuccess() {
            return success;
        }

        public String getMessage() {
            return message;
        }

        public T getData() {
            return data;
        }

        public Long getTotalCount() {
            return totalCount;
        }

        public Integer getStatusCode() {
            return statusCode;
        }
    }
}

package com.mdtlabs.coreplatform.adminservice.service.impl;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.util.ReflectionTestUtils;

import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataConflictException;

/**
 * Unit tests for the private district-code guards of {@link DistrictServiceImpl}.
 */
@ExtendWith(MockitoExtension.class)
class DistrictServiceImplTest {

    private static final String VALIDATE_CODE_FORMAT = "validateDistrictCodeFormat";
    private static final String RETHROW_ON_UNIQUE_VIOLATION = "rethrowAsDistrictCodeConflictIfUniqueViolation";
    private static final String DISTRICT_CODE = "33";

    @InjectMocks
    private DistrictServiceImpl districtService;

    @ParameterizedTest
    @ValueSource(strings = {"1", "33", "1234", "9999"})
    void validateDistrictCodeFormat_acceptsNumericCodesWithoutLeadingZero(String code) {
        assertDoesNotThrow(() -> ReflectionTestUtils.invokeMethod(districtService, VALIDATE_CODE_FORMAT, code));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "  ", "0", "033", "12345", "12a", "-5", "3.3"})
    void validateDistrictCodeFormat_rejectsBlankPaddedOversizedOrNonNumericCodes(String code) {
        assertThrows(BadRequestException.class,
                () -> ReflectionTestUtils.invokeMethod(districtService, VALIDATE_CODE_FORMAT, code));
    }

    @Test
    void validateDistrictCodeFormat_rejectsNullCode() {
        assertThrows(BadRequestException.class,
                () -> ReflectionTestUtils.invokeMethod(districtService, VALIDATE_CODE_FORMAT, (Object) null));
    }

    @Test
    void rethrowAsDistrictCodeConflict_convertsGlobalCodeIndexViolation() {
        DataIntegrityViolationException violation = new DataIntegrityViolationException("insert failed",
                new IllegalStateException("duplicate key value violates unique constraint \"district_code_active_uidx\""));

        assertThrows(DataConflictException.class, () -> ReflectionTestUtils.invokeMethod(districtService,
                RETHROW_ON_UNIQUE_VIOLATION, violation, DISTRICT_CODE));
    }

    @Test
    void rethrowAsDistrictCodeConflict_convertsDivisionCodeIndexViolation() {
        DataIntegrityViolationException violation = new DataIntegrityViolationException("insert failed",
                new IllegalStateException("violates unique constraint \"district_code_division_active_uidx\""));

        assertThrows(DataConflictException.class, () -> ReflectionTestUtils.invokeMethod(districtService,
                RETHROW_ON_UNIQUE_VIOLATION, violation, DISTRICT_CODE));
    }

    @Test
    void rethrowAsDistrictCodeConflict_ignoresOtherIntegrityViolations() {
        DataIntegrityViolationException violation = new DataIntegrityViolationException("insert failed",
                new IllegalStateException("null value in column \"name\""));

        assertDoesNotThrow(() -> ReflectionTestUtils.invokeMethod(districtService, RETHROW_ON_UNIQUE_VIOLATION,
                violation, DISTRICT_CODE));
    }

    @Test
    void rethrowAsDistrictCodeConflict_handlesViolationWithoutCauseMessage() {
        DataIntegrityViolationException violation = new DataIntegrityViolationException(null);

        assertDoesNotThrow(() -> ReflectionTestUtils.invokeMethod(districtService, RETHROW_ON_UNIQUE_VIOLATION,
                violation, DISTRICT_CODE));
    }
}

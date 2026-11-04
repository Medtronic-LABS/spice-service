package com.mdtlabs.coreplatform.spiceservice.deviceDetails.service;

import com.mdtlabs.coreplatform.commonservice.common.model.entity.DeviceDetails;
import com.mdtlabs.coreplatform.spiceservice.common.TestConstants;
import com.mdtlabs.coreplatform.spiceservice.common.TestDataProvider;
import com.mdtlabs.coreplatform.spiceservice.devicedetails.repository.DeviceDetailsRepository;
import com.mdtlabs.coreplatform.spiceservice.devicedetails.service.impl.DeviceDetailsServiceImpl;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.modelmapper.ModelMapper;
import org.springframework.dao.DataIntegrityViolationException;

import com.mdtlabs.coreplatform.commonservice.common.devicebinding.DeviceBindingService;
import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;

import java.util.List;
import java.util.Map;

import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class DeviceDetailsServiceImplTest {
    @InjectMocks
    private DeviceDetailsServiceImpl deviceDetailsServiceImpl;
    @Mock
    private DeviceDetailsRepository deviceDetailsRepository;
    @Mock
    private ModelMapper modelMapper;
    @Mock
    private DeviceBindingService deviceBindingService;

    @Test
    void getDeviceByRefId() {
        //given
        String refId = TestConstants.STRING_ONE;
        DeviceDetails deviceDetails = new DeviceDetails();
        //when
        when(deviceDetailsRepository.findFirstByRefIdAndIsDeletedFalseOrderByIdDesc(refId)).thenReturn(deviceDetails);
        //then
        DeviceDetails response = deviceDetailsServiceImpl.getDeviceByRefId(refId);
        Assertions.assertNotNull(response);
    }

    @Test
    void findByRefId() {
        //given
        String deviceInfoId = TestConstants.STRING_ONE;
        DeviceDetails deviceDetails = new DeviceDetails();
        //when
        when(deviceDetailsRepository.findFirstByRefIdAndIsDeletedFalseOrderByIdDesc(deviceInfoId)).thenReturn(deviceDetails);
        //then
        DeviceDetails response = deviceDetailsServiceImpl.findByRefId(deviceInfoId);
        Assertions.assertNotNull(response);
    }

    private static final String DEVICE = "abc123";

    /** The strict rules are the enforcement-on behaviour; the flag-off tests switch it off explicitly. */
    @org.junit.jupiter.api.BeforeEach
    void enforcementOn() {
        when(deviceBindingService.isEnforcementEnabled()).thenReturn(true);
    }

    private DeviceDetails request(String deviceId, String refId) {
        DeviceDetails request = new DeviceDetails();
        request.setId(55L);
        request.setUserId(99L);
        request.setDeviceId(deviceId);
        request.setRefId(refId);
        request.setVersionCode("120");
        request.setAesKey("key");
        return request;
    }

    private DeviceDetails activeRow(Long id, String deviceId, String refId) {
        DeviceDetails row = new DeviceDetails();
        row.setId(id);
        row.setUserId(TestConstants.ONE);
        row.setDeviceId(deviceId);
        row.setRefId(refId);
        return row;
    }

    private void stubSave() {
        when(deviceDetailsRepository.saveAndFlush(any(DeviceDetails.class))).thenAnswer(call -> {
            DeviceDetails saved = call.getArgument(0);
            if (saved.getId() == null) {
                saved.setId(7L);
            }
            return saved;
        });
    }

    @Test
    void sameDeviceSameKeysUpdatesBoundRowInPlace() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        DeviceDetails bound = activeRow(3L, DEVICE, "ref-1");
        when(deviceDetailsRepository.findByUserIdAndIsActiveTrueAndIsDeletedFalse(TestConstants.ONE))
                .thenReturn(List.of(bound));
        stubSave();

        Map<String, Long> response = deviceDetailsServiceImpl.validateDeviceDetails(request("ABC123", "ref-1"),
                "2.4.1", " Abc123 ");

        Assertions.assertEquals(3L, response.get("id"));
        verify(deviceDetailsRepository, never()).deactivateActiveByUserId(any());
        Assertions.assertEquals("2.4.1", bound.getAppVersion());
        Assertions.assertEquals("120", bound.getVersionCode());
        Assertions.assertEquals("key", bound.getAesKey());
        Assertions.assertEquals(DEVICE, bound.getDeviceId());
        Assertions.assertEquals(TestConstants.ONE, bound.getUserId(), "client supplied userId must be ignored");
        Assertions.assertNotNull(bound.getLastLoggedIn());
        TestDataProvider.cleanUp();
    }

    @Test
    void loginTimeRowWithoutRefIdIsFilledInPlace() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        DeviceDetails bound = activeRow(3L, DEVICE, null);
        when(deviceDetailsRepository.findByUserIdAndIsActiveTrueAndIsDeletedFalse(TestConstants.ONE))
                .thenReturn(List.of(bound));
        stubSave();

        deviceDetailsServiceImpl.validateDeviceDetails(request(DEVICE, "ref-1"), null, DEVICE);

        Assertions.assertEquals("ref-1", bound.getRefId());
        verify(deviceDetailsRepository, never()).deactivateActiveByUserId(any());
        TestDataProvider.cleanUp();
    }

    @Test
    void changedKeysRetireTheOldRowAndInsertANewOne() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        DeviceDetails old = activeRow(3L, DEVICE, "ref-old");
        when(deviceDetailsRepository.findByUserIdAndIsActiveTrueAndIsDeletedFalse(TestConstants.ONE))
                .thenReturn(List.of(old));
        stubSave();

        Map<String, Long> response = deviceDetailsServiceImpl.validateDeviceDetails(request(DEVICE, "ref-new"),
                null, DEVICE);

        Assertions.assertEquals(7L, response.get("id"));
        InOrder order = inOrder(deviceDetailsRepository);
        order.verify(deviceDetailsRepository).deactivateActiveByUserId(TestConstants.ONE);
        ArgumentCaptor<DeviceDetails> saved = ArgumentCaptor.forClass(DeviceDetails.class);
        order.verify(deviceDetailsRepository).saveAndFlush(saved.capture());
        Assertions.assertEquals(TestConstants.ONE, saved.getValue().getUserId());
        Assertions.assertEquals("ref-new", saved.getValue().getRefId());
        Assertions.assertTrue(saved.getValue().isActive());
        TestDataProvider.cleanUp();
    }

    @Test
    void nullInvalidOrMismatchedDeviceIdIsRejectedWithoutWriting() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        String[][] cases = {{null, DEVICE}, {"", DEVICE}, {"bad id", "bad id"}, {"other", DEVICE}, {DEVICE, null}};
        for (String[] c : cases) {
            DeviceDetails deviceDetails = request(c[0], "ref");
            Assertions.assertThrows(BadRequestException.class,
                    () -> deviceDetailsServiceImpl.validateDeviceDetails(deviceDetails, null, c[1]));
        }
        verify(deviceDetailsRepository, never()).saveAndFlush(any());
        verify(deviceDetailsRepository, never()).deactivateActiveByUserId(any());
        TestDataProvider.cleanUp();
    }

    @Test
    void whitelistedDeviceWritesNoRow() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        when(deviceBindingService.isWhitelisted(DEVICE)).thenReturn(true);

        Map<String, Long> response = deviceDetailsServiceImpl.validateDeviceDetails(request(DEVICE, "ref"), null,
                DEVICE);

        Assertions.assertTrue(response.isEmpty());
        verify(deviceDetailsRepository, never()).saveAndFlush(any());
        verify(deviceDetailsRepository, never()).deactivateActiveByUserId(any());
        TestDataProvider.cleanUp();
    }

    @Test
    void deviceActiveForAnotherUserIsRejected() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        when(deviceDetailsRepository.existsByDeviceIdIgnoreCaseAndIsActiveTrueAndIsDeletedFalseAndUserIdNot(DEVICE,
                TestConstants.ONE)).thenReturn(true);
        DeviceDetails deviceDetails = request(DEVICE, "ref");

        Assertions.assertThrows(BadRequestException.class,
                () -> deviceDetailsServiceImpl.validateDeviceDetails(deviceDetails, null, DEVICE));
        verify(deviceDetailsRepository, never()).saveAndFlush(any());
        TestDataProvider.cleanUp();
    }

    @Test
    void uniqueViolationFromConcurrentRequestIsRejected() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        when(deviceDetailsRepository.saveAndFlush(any(DeviceDetails.class)))
                .thenThrow(new DataIntegrityViolationException("uq_device_details_active_user"));
        DeviceDetails deviceDetails = request(DEVICE, "ref");

        Assertions.assertThrows(BadRequestException.class,
                () -> deviceDetailsServiceImpl.validateDeviceDetails(deviceDetails, null, DEVICE));
        TestDataProvider.cleanUp();
    }

    @Test
    void flagOffAcceptsCallWithoutDeviceHeaderAndStillStoresKeys() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        when(deviceBindingService.isEnforcementEnabled()).thenReturn(false);
        stubSave();

        Map<String, Long> response = deviceDetailsServiceImpl.validateDeviceDetails(request(DEVICE, "ref"), null, null);

        Assertions.assertEquals(7L, response.get("id"));
        ArgumentCaptor<DeviceDetails> saved = ArgumentCaptor.forClass(DeviceDetails.class);
        verify(deviceDetailsRepository).saveAndFlush(saved.capture());
        Assertions.assertEquals("key", saved.getValue().getAesKey());
        Assertions.assertTrue(saved.getValue().isActive());
        TestDataProvider.cleanUp();
    }

    @Test
    void flagOffSharedDeviceStoresKeysInactiveInsteadOfFailingOnTheUniqueIndex() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        when(deviceBindingService.isEnforcementEnabled()).thenReturn(false);
        when(deviceDetailsRepository.existsByDeviceIdIgnoreCaseAndIsActiveTrueAndIsDeletedFalseAndUserIdNot(DEVICE,
                TestConstants.ONE)).thenReturn(true);
        stubSave();

        Map<String, Long> response = deviceDetailsServiceImpl.validateDeviceDetails(request(DEVICE, "ref"), null,
                DEVICE);

        Assertions.assertEquals(7L, response.get("id"));
        ArgumentCaptor<DeviceDetails> saved = ArgumentCaptor.forClass(DeviceDetails.class);
        verify(deviceDetailsRepository).saveAndFlush(saved.capture());
        Assertions.assertFalse(saved.getValue().isActive());
        Assertions.assertEquals("ref", saved.getValue().getRefId());
        verify(deviceDetailsRepository, never()).deactivateActiveByUserId(any());
        TestDataProvider.cleanUp();
    }

    @Test
    void flagOffInvalidOrMissingDeviceIdStoresInactiveRowAndKeepsCurrentBinding() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        when(deviceBindingService.isEnforcementEnabled()).thenReturn(false);
        stubSave();

        for (String id : new String[]{null, "", "bad id"}) {
            deviceDetailsServiceImpl.validateDeviceDetails(request(id, "ref"), null, null);
        }

        ArgumentCaptor<DeviceDetails> saved = ArgumentCaptor.forClass(DeviceDetails.class);
        verify(deviceDetailsRepository, org.mockito.Mockito.times(3)).saveAndFlush(saved.capture());
        saved.getAllValues().forEach(row -> Assertions.assertFalse(row.isActive()));
        verify(deviceDetailsRepository, never()).deactivateActiveByUserId(any());
        TestDataProvider.cleanUp();
    }

    @Test
    void flagOffWhitelistedDeviceIsNotSpecialCasedAndNoWhitelistLookupHappens() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        when(deviceBindingService.isEnforcementEnabled()).thenReturn(false);
        when(deviceBindingService.isWhitelisted(DEVICE)).thenReturn(true);
        stubSave();

        Map<String, Long> response = deviceDetailsServiceImpl.validateDeviceDetails(request(DEVICE, "ref"), null,
                DEVICE);

        Assertions.assertFalse(response.isEmpty());
        verify(deviceBindingService, never()).isWhitelisted(any());
        TestDataProvider.cleanUp();
    }

    @Test
    void flagOffSameDeviceStillUpdatesBoundRowInPlace() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        when(deviceBindingService.isEnforcementEnabled()).thenReturn(false);
        DeviceDetails bound = activeRow(3L, DEVICE, "ref-1");
        when(deviceDetailsRepository.findByUserIdAndIsActiveTrueAndIsDeletedFalse(TestConstants.ONE))
                .thenReturn(List.of(bound));
        stubSave();

        Map<String, Long> response = deviceDetailsServiceImpl.validateDeviceDetails(request(DEVICE, "ref-1"), null,
                null);

        Assertions.assertEquals(3L, response.get("id"));
        verify(deviceDetailsRepository, never()).deactivateActiveByUserId(any());
        TestDataProvider.cleanUp();
    }
}

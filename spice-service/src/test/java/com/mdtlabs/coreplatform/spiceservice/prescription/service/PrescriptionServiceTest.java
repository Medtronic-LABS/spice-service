package com.mdtlabs.coreplatform.spiceservice.prescription.service;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.net.URL;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.amazonaws.services.s3.AmazonS3;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.multipart.MultipartFile;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.common.TestConstants;
import com.mdtlabs.coreplatform.spiceservice.common.TestDataProvider;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PrescriptionDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PrescriptionHistoryDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PrescriptionRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.spiceservice.prescription.service.impl.PrescriptionServiceImpl;

/**
 * <p>
 * OfflineSyncServiceTest class used to test all possible positive
 * and negative cases for all methods and conditions used in OfflineSyncServiceTest class.
 * </p>
 *
 * @author Praveen created on Mar 29, 2024
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class PrescriptionServiceTest {

    @Mock
    private AmazonS3 s3Client;

    @Mock
    private MultipartFile multipartFile;

    @InjectMocks
    private PrescriptionServiceImpl prescriptionService;

    @Mock
    private FhirServiceApiInterface fhirServiceApiInterface;

    @BeforeEach
    public void setUp() {
    }

    @Test
    void createMedicationRequest() throws IOException {
        PrescriptionRequestDTO prescriptionRequestDTO = TestDataProvider.getPrescriptionRequestDTO();
        prescriptionRequestDTO.setRequestFrom("212");
        ReflectionTestUtils.setField(prescriptionService, "signatureBucket", TestConstants.STRING_ONE);
        ReflectionTestUtils.setField(prescriptionService, "bucketName", TestConstants.STRING_ONE);
        TestDataProvider.init();
        TestDataProvider.getStaticMock();

        String originalFilename = "test.txt";
        byte[] content = "Test Content".getBytes();
        prescriptionRequestDTO.setSignatureFile(multipartFile);
        URL expectedUrl = new URL("https://example-bucket.s3.amazonaws.com/" + originalFilename);

        // Mock the behavior of MultipartFile
        when(multipartFile.getOriginalFilename()).thenReturn(originalFilename);
        when(multipartFile.getBytes()).thenReturn(content);
        when(multipartFile.getName()).thenReturn(originalFilename);

        File convertedFile = new File(Objects.requireNonNull(multipartFile.getOriginalFilename()));
        try (FileOutputStream fos = new FileOutputStream(convertedFile)) {
            fos.write(multipartFile.getBytes());
        }
        when(s3Client.getUrl(anyString(), anyString())).thenReturn(expectedUrl);

        Map<String, String> response = prescriptionService.createMedicationRequest(prescriptionRequestDTO);
        Assertions.assertNotNull(response);
        TestDataProvider.cleanUp();
    }

    @Test
    void getPrescriptionHistory() {
        //given
        RequestDTO requestDTO = new RequestDTO();
        TestDataProvider.init();
        TestDataProvider.getStaticMock();

        //when
        when(fhirServiceApiInterface.getPrescriptionHistoryList(CommonUtil.getAuthToken(), CommonUtil.getClient(), requestDTO)).thenReturn(List.of(TestDataProvider.getPrescriptionDTO()));

        //then
        List<PrescriptionDTO> response = prescriptionService.getPrescriptionHistory(requestDTO);
        Assertions.assertNotNull(response);
        TestDataProvider.cleanUp();
    }

    @Test
    void getPrescribedDetails() {
        //given
        RequestDTO requestDTO = new RequestDTO();
        TestDataProvider.init();
        TestDataProvider.getStaticMock();

        //when
        when(fhirServiceApiInterface.getPrescribedDetails(CommonUtil.getAuthToken(), CommonUtil.getClient(), requestDTO)).thenReturn(new PrescriptionHistoryDTO());

        //then
        PrescriptionHistoryDTO response = prescriptionService.getPrescribedDetails(requestDTO);
        Assertions.assertNotNull(response);
        TestDataProvider.cleanUp();
    }

    @Test
    void getPrescriptions() {
        //given
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setPrescriptionId("123");
        requestDTO.setRequestFrom("123");
        TestDataProvider.init();
        TestDataProvider.getStaticMock();

        //when
        when(fhirServiceApiInterface.getPrescriptions(CommonUtil.getAuthToken(), CommonUtil.getClient(), requestDTO)).thenReturn(List.of(TestDataProvider.getPrescriptionDTO()));

        //then
        List<PrescriptionDTO> response = prescriptionService.getPrescriptions(requestDTO);
        Assertions.assertNotNull(response);
        TestDataProvider.cleanUp();
    }

    @Test
    void removePrescription() {
        //given
        PrescriptionRequestDTO requestDTO = new PrescriptionRequestDTO();
        TestDataProvider.init();
        TestDataProvider.getStaticMock();

        //then
        prescriptionService.removePrescription(requestDTO);
        verify(fhirServiceApiInterface, atLeastOnce()).removePrescription(CommonUtil.getAuthToken(), CommonUtil.getClient(), requestDTO);
        TestDataProvider.cleanUp();
    }
}

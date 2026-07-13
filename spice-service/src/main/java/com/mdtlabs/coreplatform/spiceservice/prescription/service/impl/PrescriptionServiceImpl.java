package com.mdtlabs.coreplatform.spiceservice.prescription.service.impl;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.amazonaws.services.s3.AmazonS3;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.amazonaws.services.s3.model.PutObjectRequest;
import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.annotations.ConfigureAppType;
import com.mdtlabs.coreplatform.commonservice.common.contexts.SelectedAppTypeContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.exception.SpiceValidation;
import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;
import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.AdminServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MedicationDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PrescriptionDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PrescriptionHistoryDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PrescriptionPredictionDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PrescriptionRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.spiceservice.prescription.service.PrescriptionService;

/**
 * Implementation of the PrescriptionRequestService implementation.
 * This class provides methods to handle medical request-related operations.
 *
 * @author Yogeshwaran Mohan created on Apr 17, 2024
 */
@Service
public class PrescriptionServiceImpl implements PrescriptionService {

    private static final String PATIENT_REFERENCE_KEY = "patientReference";

    private final FhirServiceApiInterface fhirServiceApiInterface;

    private final AdminServiceApiInterface adminServiceApiInterface;

    private final AmazonS3 s3Client;

    @Value("${application.bucket.name}")
    private String bucketName;

    @Value("${application.bucket.signature-folder}")
    private String signatureBucket;

    public PrescriptionServiceImpl(FhirServiceApiInterface fhirServiceApiInterface, AmazonS3 s3Client,
                                   AdminServiceApiInterface adminServiceApiInterface) {
        this.fhirServiceApiInterface = fhirServiceApiInterface;
        this.adminServiceApiInterface = adminServiceApiInterface;
        this.s3Client = s3Client;
    }

    /**
     * Endpoint for creating Medication request
     * This method handles HTTP POST requests to Create MedicationRequest.
     *
     * @param prescriptionRequestDTO The list of prescription DTO containing Prescription details to be saved.
     * @return ResponseEntity containing the response DTO indicating the result of the operation.
     * @throws IOException
     */
    @ConfigureAppType
    @Override
    public Map<String, String> createMedicationRequest(PrescriptionRequestDTO prescriptionRequestDTO) throws IOException {
        String signature = uploadSignature(prescriptionRequestDTO.getSignatureFile(),
                prescriptionRequestDTO.getEncounter().getPatientReference());
        prescriptionRequestDTO.setSignature(signature);
        prescriptionRequestDTO.setSignatureFile(null);
        setMedicationName(prescriptionRequestDTO);
        if (Constants.NON_COMMUNITY.equals(SelectedAppTypeContextHolder.get())) {
            Map<String, Object> ncdResponse = fhirServiceApiInterface.updateNcdPrescriptionRequest(
                    CommonUtil.getAuthToken(), CommonUtil.getClient(), prescriptionRequestDTO);
            Map<String, String> response = new HashMap<>();
            response.put(Constants.ENCOUNTER_ID, (String) ncdResponse.get(Constants.ENCOUNTER_ID));
            response.put(PATIENT_REFERENCE_KEY, (String) ncdResponse.get(PATIENT_REFERENCE_KEY));
            return response;
        } else {
            return fhirServiceApiInterface.updatePrescriptionRequest(CommonUtil.getAuthToken(), CommonUtil.getClient(), prescriptionRequestDTO);
        }
    }

    /**
     * {@inheritDoc}
     *
     * @throws IOException
     */
    public String uploadSignature(MultipartFile file, String patientId) throws IOException {
        File fileObj = convertMultipartFileToFile(file);
        Instant instant = Instant.now();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS")
                .withZone(ZoneId.of(com.mdtlabs.coreplatform.commonservice.common.Constants.TIMEZONE_UTC));
        String timestamp = formatter.format(instant);
        String fileName = StringUtil.concatString(patientId, com.mdtlabs.coreplatform.commonservice.common.Constants.UNDER_SCORE,
                timestamp, com.mdtlabs.coreplatform.commonservice.common.Constants.UNDER_SCORE,
                Constants.SIGNATURE_FILE_NAME);
        s3Client.putObject(new PutObjectRequest(bucketName, signatureBucket.concat(fileName), fileObj));
        String url = s3Client.getUrl(bucketName, signatureBucket.concat(fileName)).toString();
        Files.delete(fileObj.toPath());
        return url;
    }

    /**
     * <p>
     * To convert the multipart file to file object.
     * </p>
     *
     * @param file - multipart file
     * @return File - file
     */
    private File convertMultipartFileToFile(MultipartFile file) {
        File convertedFile = new File(file.getOriginalFilename());
        try (FileOutputStream fos = new FileOutputStream(convertedFile)) {
            fos.write(file.getBytes());
        } catch (IOException e) {
            Logger.logError(e);
            throw new SpiceValidation(1514, e.getMessage());
        }
        return convertedFile;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<PrescriptionDTO> getPrescriptionHistory(RequestDTO request) {
        return fhirServiceApiInterface.getPrescriptionHistoryList(CommonUtil.getAuthToken(), CommonUtil.getClient(), CommonUtil.getTenantId(), request);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public PrescriptionHistoryDTO getPrescribedDetails(RequestDTO request) {
        PrescriptionHistoryDTO prescriptionHistoryDTO = fhirServiceApiInterface.getPrescribedDetails(CommonUtil.getAuthToken(), CommonUtil.getClient(), CommonUtil.getTenantId(), request);
        getMedicationName(prescriptionHistoryDTO.getPrescriptions());
        return prescriptionHistoryDTO;
    }

    /**
     * {@inheritDoc}
     */
    @ConfigureAppType
    @Override
    public List<PrescriptionDTO> getPrescriptions(RequestDTO requestDTO) {
        List<PrescriptionDTO> prescriptions;
        if (Constants.NON_COMMUNITY.equals(SelectedAppTypeContextHolder.get())) {
            prescriptions = fhirServiceApiInterface.getNcdPrescriptions(CommonUtil.getAuthToken(), CommonUtil.getClient(), requestDTO);
        } else {
            prescriptions = fhirServiceApiInterface.getPrescriptions(CommonUtil.getAuthToken(), CommonUtil.getClient(), requestDTO);
        }
        getMedicationName(prescriptions);
        return prescriptions;
    }

    /**
     * {@inheritDoc}
     */
    public List<PrescriptionDTO> getPrescriptionsGroupedByRegimenLine(RequestDTO requestDTO) {
        return fhirServiceApiInterface.getPrescriptionsGroupedByRegimenLine(CommonUtil.getAuthToken(), CommonUtil.getClient(), requestDTO);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void removePrescription(List<PrescriptionRequestDTO> prescriptionRequestList) {
        if (Objects.isNull(prescriptionRequestList) || prescriptionRequestList.isEmpty()){
            throw new SpiceValidation(20009);
        }
        fhirServiceApiInterface.removePrescription(CommonUtil.getAuthToken(), CommonUtil.getClient(), CommonUtil.getTenantId(), prescriptionRequestList);
    }

    /**
     * {@inheritDoc}
     */
    public Map<String, String> updateFillPrescription(PrescriptionRequestDTO prescriptionRequestDTO) {
        return fhirServiceApiInterface.updatePrescriptionDispense(CommonUtil.getAuthToken(), CommonUtil.getClient(), prescriptionRequestDTO);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<PrescriptionDTO> getFillPrescriptions(RequestDTO request) {
        return fhirServiceApiInterface.getPrecriptionDispenseList(CommonUtil.getAuthToken(), CommonUtil.getClient(), request);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<PrescriptionDTO> getRefillPrescriptionHistory(RequestDTO request) {
        return fhirServiceApiInterface.getPrescriptionDispenseHistory(CommonUtil.getAuthToken(), CommonUtil.getClient(), request);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public PrescriptionPredictionDTO getPrescriptionPrediction(RequestDTO request) {
        return fhirServiceApiInterface.getPrescriptionPrediction(CommonUtil.getAuthToken(), CommonUtil.getClient(), request);
    }

    /**
     * The medication IDs from each PrescriptionDTO object in the list,
     * filters out any null values, converts them to Long, and collects
     * them into a new list called medicationIds  and concat
     * the medication name with dosage form.
     *
     * @param prescriptions The list of prescriptions are given
     **/
    private void getMedicationName(List<PrescriptionDTO> prescriptions) {
        if (Objects.nonNull(prescriptions) && !prescriptions.isEmpty()) {
            List<Long> medicationIds = prescriptions.stream()
                    .map(PrescriptionDTO::getMedicationId)
                    .filter(Objects::nonNull)
                    .map(Long::valueOf)
                    .toList();
            Map<Long, MedicationDTO> medicationNames = adminServiceApiInterface
                    .getMedicationDetailsByIds(CommonUtil.getAuthToken(), CommonUtil.getClient(), medicationIds);
            prescriptions.forEach(
                    prescription -> {
                        if (Objects.nonNull(prescription.getMedicationId())
                                && Objects.nonNull(medicationNames.get(Long.valueOf(prescription.getMedicationId())))) {
                            MedicationDTO medicationDTO = medicationNames.get(Long.valueOf(prescription.getMedicationId()));
                            prescription.setMedicationName(StringUtil.getCommaSeparatedValues(
                                    List.of(medicationDTO.getName(), medicationDTO.getDosageFormName())));
                        }
                    }
            );
        }
    }

    /**
     * The medication IDs from each PrescriptionDTO object in the list,
     * filters out any null values, converts them to Long, and collects
     * them into a new list called medicationIds and concat
     * the medication name with dosage form.
     *
     * @param prescriptionRequestDTO The saved prescription is given
     **/
    private void setMedicationName(PrescriptionRequestDTO prescriptionRequestDTO) {
        if (Objects.nonNull(prescriptionRequestDTO.getPrescriptions()) &&
                !prescriptionRequestDTO.getPrescriptions().isEmpty()) {
            List<Long> medicationIds = prescriptionRequestDTO.getPrescriptions().stream()
                    .map(PrescriptionDTO::getMedicationId)
                    .filter(Objects::nonNull)
                    .map(Long::valueOf)
                    .toList();
            Map<Long, MedicationDTO> medicationNames = adminServiceApiInterface
                    .getMedicationDetailsByIds(CommonUtil.getAuthToken(), CommonUtil.getClient(), medicationIds);
            prescriptionRequestDTO.getPrescriptions().forEach(
                    prescriptionDTO -> {
                        if (Objects.nonNull(prescriptionDTO.getMedicationId())
                                && Objects.nonNull(medicationNames.get(Long.valueOf(prescriptionDTO.getMedicationId())))) {
                            prescriptionDTO.setMedicationName(medicationNames.get(
                                    Long.valueOf(prescriptionDTO.getMedicationId())).getName());
                        }
                    }
            );
        }
    }
}

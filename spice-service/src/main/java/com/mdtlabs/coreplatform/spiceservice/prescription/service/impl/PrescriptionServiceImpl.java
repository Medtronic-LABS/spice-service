package com.mdtlabs.coreplatform.spiceservice.prescription.service.impl;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.text.SimpleDateFormat;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import com.mdtlabs.coreplatform.common.model.dto.spice.FillPrescriptionRequestDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.FillPrescriptionResponseDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.OtherMedicationDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.PrescriptionDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.PrescriptionHistoryResponse;
import com.mdtlabs.coreplatform.common.model.dto.spice.PrescriptionRequestDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.QualipharmCommodityDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.QualipharmPrescriptionDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.QualipharmPrescriptionResponseDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.RequestDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.SearchRequestDTO;
import com.mdtlabs.coreplatform.common.model.entity.spice.Medication;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientTracker;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientVisit;
import com.mdtlabs.coreplatform.common.model.entity.spice.Prescription;
import com.mdtlabs.coreplatform.common.model.entity.spice.PrescriptionHistory;
import com.mdtlabs.coreplatform.spiceservice.QualipharmApiInterface;
import feign.FeignException;
import org.modelmapper.Conditions;
import org.modelmapper.ModelMapper;
import org.modelmapper.TypeToken;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.multipart.MultipartFile;

import com.amazonaws.services.s3.AmazonS3;
import com.amazonaws.services.s3.model.PutObjectRequest;
import com.mdtlabs.coreplatform.common.Constants;
import com.mdtlabs.coreplatform.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.common.contexts.UserSelectedTenantContextHolder;
import com.mdtlabs.coreplatform.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.common.exception.DataNotAcceptableException;
import com.mdtlabs.coreplatform.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.common.exception.SpiceValidation;
import com.mdtlabs.coreplatform.common.logger.Logger;
import com.mdtlabs.coreplatform.common.model.entity.Site;
import com.mdtlabs.coreplatform.common.util.CommonUtil;
import com.mdtlabs.coreplatform.common.util.DateUtil;
import com.mdtlabs.coreplatform.spiceservice.AdminApiInterface;
import com.mdtlabs.coreplatform.spiceservice.common.mapper.PrescriptionMapper;
import com.mdtlabs.coreplatform.spiceservice.patienttracker.service.PatientTrackerService;
import com.mdtlabs.coreplatform.spiceservice.patienttreatmentplan.service.PatientTreatmentPlanService;
import com.mdtlabs.coreplatform.spiceservice.patientvisit.service.PatientVisitService;
import com.mdtlabs.coreplatform.spiceservice.prescription.repository.PrescriptionHistoryRepository;
import com.mdtlabs.coreplatform.spiceservice.prescription.repository.PrescriptionRepository;
import com.mdtlabs.coreplatform.spiceservice.prescription.service.PrescriptionService;

/**
 * <p>
 * This service class contain all the business logic for prescription module and
 * perform all the user operation here.
 * </p>
 *
 * @author VigneshKumar created on Jun 30, 2022
 */
@Service
@Validated
public class PrescriptionServiceImpl implements PrescriptionService {

    @Value("${application.bucket.name}")
    private String bucketName;

    @Value("${app.qualipharmUrl}")
    private String qualipharmUrl;

    @Value("${app.qualipharmUsername}")
    private String qualipharmUsername;

    @Value("${app.qualipharmPassword}")
    private String qualipharmPassword;
    
    private ModelMapper modelMapper = new ModelMapper();
    
    @Autowired
    private AdminApiInterface adminApiInterface;
    
    @Autowired
    private AmazonS3 s3Client;

    @Autowired
    private RedisTemplate<String, String> redisTemplate;

    @Autowired
    private QualipharmApiInterface qualipharmApiInterface;
    
    @Autowired
    private PrescriptionHistoryRepository prescriptionHistoryRepository;
    
    @Autowired
    private PrescriptionMapper prescriptionMapper;

    @Autowired
    private PrescriptionRepository prescriptionRepository;
    
    @Autowired
    private PatientTrackerService patientTrackerService;
    
    @Autowired
    private PatientTreatmentPlanService patientTreatmentPlanService;

    @Autowired
    private PatientVisitService patientVisitService;

    /**
     * {@inheritDoc}
     * @throws IOException 
     */
    @Transactional
    public void createOrUpdatePrescription(PrescriptionRequestDTO prescriptionRequestDto) throws IOException {
        if (Objects.isNull(prescriptionRequestDto)) {
            throw new BadRequestException(1000);
        }

        String signature = uploadSignature(prescriptionRequestDto.getSignatureFile(),
            prescriptionRequestDto.getPatientTrackId(), prescriptionRequestDto.getPatientVisitId());
        List<PrescriptionDTO> prescriptionList = prescriptionRequestDto.getPrescriptionList();
        boolean isOtherPrescriptionPresent = prescriptionList.stream()
            .anyMatch(prescriptionDto -> prescriptionDto.getMedicationId() == Constants.MINUS_ONE);

        OtherMedicationDTO otherMedication = isOtherPrescriptionPresent ? getOtherMedication() : null;
        constructAndSavePrescriptionList(prescriptionList, prescriptionRequestDto, otherMedication, signature);
    }

    /**
     * <p>
     * To get other medication details.
     * </p>
     *
     * @return OtherMedicationDTO
     */
    private OtherMedicationDTO getOtherMedication() {
        long countryId = UserContextHolder.getUserDto().getCountry().getId();
        return adminApiInterface
                .getOtherMedication(CommonUtil.getAuthToken(), UserSelectedTenantContextHolder.get(), countryId)
                .getBody();
    }

    /**
     * </p>
     * To add new prescriptions.
     * </p>
     *
     * @param prescriptions - entity
     */
    private void addNewPrescriptions(List<Prescription> prescriptions) {
        List<Prescription> addedPrescriptions = prescriptionRepository.saveAll(prescriptions);
        addPrescriptionHistoryData(addedPrescriptions, Constants.BOOLEAN_FALSE);
    }

    /**
     * <p>
     * To update the list of Prescriptions.
     * </p>
     *
     * @param prescriptions - list of prescription entity
     */
    private void updatePrescriptions(List<Prescription> prescriptions) {
        Set<Long> prescriptionIds = prescriptions.stream().map(Prescription::getId)
            .collect(Collectors.toSet());
        if (prescriptionIds.size() != prescriptions.size()) {
            throw new DataNotAcceptableException(1505);
        }
        List<Prescription> existingPrescriptions = prescriptionRepository.getPrescriptions(prescriptionIds);
        if (prescriptions.size() != existingPrescriptions.size()) {
            throw new DataNotAcceptableException(1505);
        }
        List<Prescription> existingPrescriptionsToUpdate = new ArrayList<>();
        for (Prescription existingPrescripiton : existingPrescriptions) {
            Prescription prescriptionToUpdate = prescriptions.stream()
                .filter(prescription -> (Objects.equals(prescription.getId(), existingPrescripiton.getId())))
                .findFirst().orElseThrow(() -> new DataNotAcceptableException(1506));

            prescriptionToUpdate.setPrescriptionFilledDays(Constants.ZERO);
            prescriptionToUpdate.setRemainingPrescriptionDays(prescriptionToUpdate.getPrescribedDays());
            existingPrescriptionsToUpdate.add(prescriptionToUpdate);
        }

        List<Prescription> updatedPrescriptions = prescriptionRepository.saveAll(existingPrescriptionsToUpdate);
        addPrescriptionHistoryData(updatedPrescriptions, Constants.BOOLEAN_FALSE);
    }

    /**
     * <p>
     * To add the prescription history request.
     * </p>
     *
     * @param prescriptions - list of prescription entity
     */
    private void addPrescriptionHistoryData(List<Prescription> prescriptions,
        boolean addRefillDate) {
        modelMapper.getConfiguration().setPropertyCondition(Conditions.isNotNull()).setFullTypeMatchingRequired(true);
        List<PrescriptionHistory> prescriptionHistories = modelMapper.map(prescriptions, 
            new TypeToken<List<PrescriptionHistory>>() {}.getType());

        if (addRefillDate) {
            prescriptionHistories.stream().forEach(presc -> {
                presc.setLastRefillDate(new Date());
                presc.setId(null);
            });
        } else {
            prescriptionHistories.stream().forEach(presc -> presc.setId(null));
        }
        prescriptionHistoryRepository.saveAll(prescriptionHistories);
    }

    /**
     * <p>
     * To update the screening status in the patient visit entity.
     * </p>
     *
     * @param prescriptionRequestDto - entity
     */
    public void updatePrescriptionPatientVisit(PrescriptionRequestDTO prescriptionRequestDto) {
        PatientVisit patientVisit = patientVisitService.getPatientVisitById(prescriptionRequestDto.getPatientVisitId());
        patientVisit.setPrescription(Constants.BOOLEAN_TRUE);
        patientVisitService.updatePatientVisit(patientVisit);
    }

    /**
     * {@inheritDoc}
     */
    public List<PrescriptionDTO> getPrescriptions(RequestDTO prescriptionListRequestDto) {
        if (Objects.isNull(prescriptionListRequestDto.getPatientTrackId())) {
            throw new DataNotAcceptableException(1256);
        }
        List<Prescription> prescriptions = prescriptionRepository.findByPatientTrackIdAndIsDeleted(
            prescriptionListRequestDto.getPatientTrackId(), prescriptionListRequestDto.getIsDeleted());
        if (prescriptions.isEmpty()) {
            return new ArrayList<>();
        }
        modelMapper.getConfiguration().setPropertyCondition(Conditions.isNotNull())
                .setFullTypeMatchingRequired(Constants.BOOLEAN_TRUE);
        List<PrescriptionDTO> prescriptionsList = new ArrayList<>();
        prescriptions.stream().forEach(prescription -> {
            Date prescribedSince = DateUtil.subtractDates(prescription.getEndDate(),
                (prescription.getPrescribedDays() - Constants.ONE));
            int prescriptionRemainingDays = Constants.ZERO;
            if (DateUtil.isSameDate(new Date(), prescription.getEndDate())) {
                prescriptionRemainingDays = Constants.ONE;
            } else if (prescription.getEndDate().after(new Date())) {
                prescriptionRemainingDays = DateUtil.getCalendarDiff(new Date(), prescription.getEndDate())
                    + Constants.TWO;
            }
            PrescriptionDTO prescriptionDto = new PrescriptionDTO();
            prescriptionDto.setPrescribedSince(prescribedSince);
            prescriptionDto.setPrescriptionRemainingDays(prescriptionRemainingDays);
            prescription.setRemainingPrescriptionDays(prescriptionRemainingDays);
            modelMapper.map(prescription, prescriptionDto);
            prescriptionsList.add(prescriptionDto);
        });
        return prescriptionsList;
    }
    
    /**
     * {@inheritDoc}
     */
    public List<PrescriptionHistory> getPrescriptions(Long patientVisitId) {
        return prescriptionHistoryRepository.getPrescriptions(patientVisitId);
    }

    /**
     * {@inheritDoc}
     */
    public PrescriptionHistoryResponse listPrescriptionHistoryData(RequestDTO prescriptionListRequestDto) {
        if (Objects.isNull(prescriptionListRequestDto.getPatientTrackId())) {
            throw new DataNotAcceptableException(1256);
        }
        List<Map<String, Object>> patientVisitDates = new ArrayList<>();
        if (prescriptionListRequestDto.isLatestRequired()
            && Objects.isNull(prescriptionListRequestDto.getPatientVisitId())) {
            List<PatientVisit> patientVisits = patientVisitService.getPatientVisitDates(
                prescriptionListRequestDto.getPatientTrackId(), null, null, Constants.BOOLEAN_TRUE);
            if(!patientVisits.isEmpty()) {     
                patientVisits.stream().forEach(patientVisit -> patientVisitDates
                        .add(Map.of(Constants.ID, patientVisit.getId(), Constants.VISIT_DATE, patientVisit.getVisitDate())));
                prescriptionListRequestDto
                .setPatientVisitId(patientVisits.get(patientVisits.size() - Constants.ONE).getId());
            }
        }

        List<PrescriptionHistory> prescriptionHistories = prescriptionHistoryRepository.getPrescriptionHistory(
            prescriptionListRequestDto.getPrescriptionId(), prescriptionListRequestDto.getPatientVisitId(),
            prescriptionListRequestDto.getPatientTrackId());
        PrescriptionHistoryResponse prescriptionHistoryResponse = new PrescriptionHistoryResponse();
        prescriptionHistoryResponse.setPatientPrescription(prescriptionHistories);
        prescriptionHistoryResponse.setPrescriptionHistoryDates(patientVisitDates);
        return prescriptionHistoryResponse;
    }

    /**
     * {@inheritDoc}
     */
    @Transactional
    public void removePrescription(RequestDTO prescriptionListRequestDto) {
        if (Objects.isNull(prescriptionListRequestDto.getPatientVisitId())) {
            throw new DataNotAcceptableException(1508);
        }
        if (Objects.isNull(prescriptionListRequestDto.getPatientTrackId())) {
            throw new DataNotAcceptableException(1256);
        }
        Prescription prescriptionToBeDeleted = prescriptionRepository.findById(prescriptionListRequestDto.getId())
            .orElseThrow(() -> new DataNotAcceptableException(1506));

        prescriptionToBeDeleted.setDeleted(Constants.BOOLEAN_TRUE);
        prescriptionToBeDeleted.setDiscontinuedOn(new Date());
        prescriptionToBeDeleted.setDiscontinuedReason(prescriptionListRequestDto.getDiscontinuedReason());
        prescriptionToBeDeleted.setTenantId(prescriptionListRequestDto.getTenantId());
        prescriptionRepository.save(prescriptionToBeDeleted);
        updateMedicationPrescribed(prescriptionListRequestDto.getPatientTrackId(), Constants.BOOLEAN_FALSE,
            Constants.BOOLEAN_TRUE);
    }

    /**
     * {@inheritDoc}
     */
    public List<FillPrescriptionResponseDTO> getFillPrescriptions(SearchRequestDTO searchRequestDto) {
        if (Objects.isNull(searchRequestDto.getPatientTrackId())) {
            throw new DataNotAcceptableException(1256);
        }
        List<Prescription> prescriptions = prescriptionRepository
            .getRefillPrescriptions(searchRequestDto.getPatientTrackId(), Constants.ZERO, Constants.BOOLEAN_FALSE);
        prescriptions.stream().forEach(prescription -> prescription.setProductNumber(prescription.getMedicationId().getProductNumber()));
        modelMapper.getConfiguration().setPropertyCondition(Conditions.isNotNull())
                .setFullTypeMatchingRequired(Constants.BOOLEAN_TRUE);
        return modelMapper.map(prescriptions, new TypeToken<List<FillPrescriptionResponseDTO>>() {
        }.getType());
    }

    /**
     * {@inheritDoc}
     */
    @Transactional
    public List<QualipharmPrescriptionResponseDTO> updateFillPrescription(FillPrescriptionRequestDTO fillPrescriptionRequestDto) {
        if (Objects.isNull(fillPrescriptionRequestDto.getPatientTrackId())
                || Objects.isNull(fillPrescriptionRequestDto.getPatientVisitId())) {
            throw new DataNotAcceptableException(1502);
        }
        if (Objects.isNull(fillPrescriptionRequestDto.getPrescriptions())
                || fillPrescriptionRequestDto.getPrescriptions().isEmpty()) {
            throw new DataNotAcceptableException(1512);
        }

        List<PrescriptionDTO> prescriptions = fillPrescriptionRequestDto.getPrescriptions();
        List<QualipharmPrescriptionResponseDTO> qualipharmPrescriptionList = new ArrayList<>();
        List<Long> prescriptionIds = prescriptions.stream().map(PrescriptionDTO::getId).toList();
        List<Prescription> existingPrescriptions = prescriptionRepository.getActivePrescriptions(prescriptionIds,
                Constants.BOOLEAN_FALSE);
        List<Prescription> prescriptionsToUpdate = new ArrayList<>();
        PatientTracker patientTracker = patientTrackerService.getPatientTrackerById(fillPrescriptionRequestDto.getPatientTrackId());
        Site site = getSiteDetail(patientTracker.getSiteId());
        boolean isQualipharmEnabledSite = (!Objects.isNull(site) && !Objects.isNull(site.getIsQualipharmEnabledSite())) && site.getIsQualipharmEnabledSite();
        Medication otherMedication = null;
        if (isQualipharmEnabledSite) {
            otherMedication = getMedicationByName(Constants.QUALIPHARM_OTHER);
        }
        List<QualipharmCommodityDTO> commodities = new ArrayList<>();
        for (PrescriptionDTO prescription : prescriptions) {
            Prescription existingPrescription = existingPrescriptions.stream()
                    .filter(existing -> Objects.equals(existing.getId(), prescription.getId())).findFirst()
                    .orElseThrow(() -> new DataNotFoundException(1510));
            if (existingPrescription.getRemainingPrescriptionDays() < prescription.getPrescriptionFilledDays()) {
                throw new DataNotAcceptableException(1511);
            }
            if (isQualipharmEnabledSite && prescription.getPrescriptionFilledDays() > 0) {
                qualipharmPrescriptionList.add(addProductToQualipharm(commodities, prescription, otherMedication));
            }
            prescriptionsToUpdate.add(
                    prescriptionMapper.setPrescription(existingPrescription, prescription, fillPrescriptionRequestDto));
        }
        if (isQualipharmEnabledSite && !commodities.isEmpty()) {
            createPrescriptionInQualipharm(commodities, patientTracker, site);
        }
        List<Prescription> updatedPrescriptions = prescriptionRepository.saveAll(prescriptionsToUpdate);
        addPrescriptionHistoryData(updatedPrescriptions, Constants.BOOLEAN_TRUE);
        updateMedicationPrescribed(fillPrescriptionRequestDto.getPatientTrackId(), Constants.BOOLEAN_FALSE,
                Constants.BOOLEAN_FALSE);
        return qualipharmPrescriptionList;
    }

    private Site getSiteDetail(Long siteId) {
        String token = CommonUtil.getAuthToken();
        Long tenantId = UserSelectedTenantContextHolder.get();

        return adminApiInterface
                .getSiteById(token, tenantId, siteId)
                .getBody();
    }

    private Medication getMedicationByName(String name) {
        RequestDTO request = new RequestDTO();
        request.setName(name);
        String token = CommonUtil.getAuthToken();
        Long tenantId = UserSelectedTenantContextHolder.get();
        return adminApiInterface
                .getMedicationByName(token, tenantId, request)
                .getBody();
    }

    private void createPrescriptionInQualipharm(List<QualipharmCommodityDTO> commodityDTOS, PatientTracker patientTracker, Site site) {
        String accessToken = getQualiPharmAccessToken();
        QualipharmPrescriptionDTO prescriptionDTO = new QualipharmPrescriptionDTO();
        SimpleDateFormat dateFormat = new SimpleDateFormat(Constants.DATE_FORMAT_YYYY_MM_DD);
        prescriptionDTO.setCommodities(commodityDTOS);
        prescriptionDTO.setNotes("");
        prescriptionDTO.setId(UUID.randomUUID().toString());
        Map<String, Object> patient = Map.of(Constants.NAME, patientTracker.getFirstName().concat(patientTracker.getLastName()),
                Constants.ID, patientTracker.getId().toString(), Constants.AGE, patientTracker.getAge());
        prescriptionDTO.setPatient(patient);
        Map<String, Object> facility = Map.of(Constants.NAME, site.getName(), Constants.ID, site.getMflCode());
        prescriptionDTO.setFacility(facility);
        prescriptionDTO.setDate(dateFormat.format(new Date()));
        try {
            qualipharmApiInterface.createPrescription(Constants.BEARER + accessToken, prescriptionDTO);
        } catch (FeignException exp) {
            if (exp.status() == 401) {
                Logger.logInfo("Qualipharm token expired");
                try {
                    redisTemplate.delete(Constants.QUALIPHARM_ACCESS_TOKEN);
                } catch (Exception exception) {
                    Logger.logError(exception);
                }
                createPrescriptionInQualipharm(commodityDTOS, patientTracker, site);
            } else {
                Logger.logInfo(exp.getMessage());
                throw new BadRequestException(20037);
            }
        }
    }

    private QualipharmPrescriptionResponseDTO addProductToQualipharm(List<QualipharmCommodityDTO> commodities, PrescriptionDTO prescription, Medication otherMedication) {
        try {
            String accessToken = getQualiPharmAccessToken();
            if (Objects.isNull((prescription.getProductNumber())) && !Objects.isNull(otherMedication)) {
                prescription.setProductNumber(otherMedication.getProductNumber());
            }
            List<Map<String, Object>> products = qualipharmApiInterface.getProduct(Constants.BEARER + accessToken, prescription.getProductNumber());
            Map<String, Object> product = !products.isEmpty() ? products.get(0) : null;
            QualipharmPrescriptionResponseDTO qualipharmPrescriptionResponse = new QualipharmPrescriptionResponseDTO();
            QualipharmCommodityDTO commodityDTO = new QualipharmCommodityDTO();

            if (!Objects.isNull(product) && !Objects.isNull(product.get(Constants.AVAILABLE_STOCK)) &&
                    Integer.parseInt(product.get(Constants.AVAILABLE_STOCK).toString()) > 0) {
               Integer availableStock = Integer.parseInt(product.get(Constants.AVAILABLE_STOCK).toString());
                Integer doseFrequencyValue = Constants.DOSE_FREQUENCY.get(prescription.getDosageFrequencyName());
                int requestedDays = prescription.getPrescriptionFilledDays();
                int requiredQuantity = doseFrequencyValue * requestedDays;
                int  dispensedDays = availableStock >= requiredQuantity
                        ? prescription.getPrescriptionFilledDays()
                        : (int)(availableStock / doseFrequencyValue);
                int quantity = doseFrequencyValue * dispensedDays;
                commodityDTO.setQuantity(quantity);
                commodityDTO.setId(prescription.getProductNumber());
                commodityDTO.setName(prescription.getMedicationName());
                commodityDTO.setDose(doseFrequencyValue.toString());
                commodityDTO.setPrescription_id(prescription.getId().toString());
                commodityDTO.setNotes(prescription.getInstructionNote());
                commodities.add(commodityDTO);
                qualipharmPrescriptionResponse.setMedicationName(prescription.getMedicationName());
                qualipharmPrescriptionResponse.setRequestedDays(requestedDays);
                qualipharmPrescriptionResponse.setDispensedDays(dispensedDays);
                prescription.setPrescriptionFilledDays(dispensedDays);
            } else {
                qualipharmPrescriptionResponse.setMedicationName(prescription.getMedicationName());
                qualipharmPrescriptionResponse.setRequestedDays(prescription.getPrescriptionFilledDays());
                qualipharmPrescriptionResponse.setDispensedDays(0);
                prescription.setPrescriptionFilledDays(0);
            }
            return qualipharmPrescriptionResponse;
        } catch (FeignException exp) {
            if (exp.status() == 401) {
                Logger.logInfo("Qualipharm token expired");
                try {
                    redisTemplate.delete(Constants.QUALIPHARM_ACCESS_TOKEN);
                } catch (Exception exception) {
                    Logger.logError(exception);
                }
                return addProductToQualipharm(commodities, prescription, otherMedication);
            } else {
                Logger.logInfo(exp.getMessage());
                throw new BadRequestException(20037);
            }
        }
    }


    private String getQualiPharmAccessToken() {
        String accessToken = null;
        try {
            accessToken = redisTemplate.opsForValue().get(Constants.QUALIPHARM_ACCESS_TOKEN);
            if (Objects.isNull(accessToken)) {
                Map<String, String> requestMap = new HashMap<>();
                requestMap.put(Constants.USERNAME, qualipharmUsername);
                requestMap.put(Constants.PASSWORD, qualipharmPassword);
                Map<String, Object> qualipharmResponse = qualipharmApiInterface.loginQualipharm(requestMap);
                accessToken = qualipharmResponse.get(Constants.TOKEN).toString();
                redisTemplate.opsForValue().append(Constants.QUALIPHARM_ACCESS_TOKEN, accessToken);
            }
        } catch (Exception exception) {
            Logger.logError(exception.getMessage(), exception);
            Logger.logInfo(exception.getMessage());
            throw new BadRequestException(20037);
        }
        return accessToken;
    }

    private void updateMedicationPrescribed(Long patientTrackId, boolean isMedicationPrescribed, boolean updateDate) {
        Date nextMedicalReviewDate = null;
        Date lastReviewDate = null;
        if (updateDate) {
            nextMedicalReviewDate = patientTreatmentPlanService.getNextFollowUpDate(patientTrackId,
                    Constants.FREQUENCY_MEDICAL_REVIEW);
            lastReviewDate = new Date();
        }
        if (!isMedicationPrescribed) {
            if (prescriptionRepository
                .findByPatientTrackIdAndRemainingPrescriptionDaysGreaterThanAndIsDeletedFalse(patientTrackId, Constants.ZERO)
                .isEmpty()) {
                patientTrackerService.updateForFillPrescription(patientTrackId, Constants.BOOLEAN_FALSE,
                    lastReviewDate, nextMedicalReviewDate);
            }
        } else {
            patientTrackerService.updateForFillPrescription(patientTrackId, Constants.BOOLEAN_TRUE, lastReviewDate,
                nextMedicalReviewDate);
        }
    }

    /**
     * {@inheritDoc}
     */
    public List<PrescriptionHistory> getRefillPrescriptionHistory(SearchRequestDTO searchRequestDto) {
        if (Objects.isNull(searchRequestDto.getPatientTrackId())
            || Objects.isNull(searchRequestDto.getLastRefillVisitId())) {
            throw new DataNotAcceptableException(1502);
        }

        return prescriptionHistoryRepository.getFillPrescriptionHistory(searchRequestDto.getPatientTrackId(),
                searchRequestDto.getLastRefillVisitId());
    }

    /**
     * {@inheritDoc}
     * @throws IOException 
     */
    public String uploadSignature(MultipartFile file, Long patientTrackId, Long patientVisitId) throws IOException {
        File fileObj = convertMultipartFileToFile(file);
        Instant instant = Instant.now();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern(Constants.SIGNATURE_DATE_FORMAT)
            .withZone(ZoneId.of(Constants.TIMEZONE_UTC));
        String timestamp = formatter.format(instant);
        String fileName = patientTrackId.toString().concat(Constants.UNDER_SCORE).concat(patientVisitId.toString())
            .concat(Constants.UNDER_SCORE).concat(timestamp).concat(Constants.UNDER_SCORE)
            .concat(Constants.PRESCRIPTION_FORMAT);
        s3Client.putObject(new PutObjectRequest(bucketName, fileName, fileObj));
        String url = s3Client.getUrl(bucketName, fileName).toString();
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
    public List<Prescription> findByPatientTrackIdAndPatientVisitIdAndIsDeleted(Long patientTrackId,
        Long patientVisitId, boolean isDeleted) {
        return prescriptionRepository.findByPatientTrackIdAndPatientVisitIdAndIsDeleted(patientTrackId, patientVisitId,
                isDeleted);
    }

    /**
     * {@inheritDoc}
     */
    public int getPrecriptionCount(Date endDate, Long patientTrackId) {
        return prescriptionRepository.getPrecriptionCount(endDate, patientTrackId);
    }
    
    /**
     * <p>
     * To construct and save the prescriptions.
     * </p>
     *
     * @param prescriptionList - prescription list
     * @param prescriptionRequestDto - prescription request data
     * @param otherMedication - other medication details
     */
    private void constructAndSavePrescriptionList(List<PrescriptionDTO> prescriptionList,
        PrescriptionRequestDTO prescriptionRequestDto, OtherMedicationDTO otherMedication, String signature) {
        modelMapper.getConfiguration().setPropertyCondition(Conditions.isNotNull()).setFullTypeMatchingRequired(true);
        List<Prescription> prescriptionListToCreate = new ArrayList<>();
        List<Prescription> prescriptionListToUpdate = new ArrayList<>();
        for (PrescriptionDTO prescriptionDto : prescriptionList) {
            if (!Objects.isNull(prescriptionDto.getIsDeleted())
                && Objects.equals(Constants.BOOLEAN_TRUE, prescriptionDto.getIsDeleted())) {
                throw new DataNotAcceptableException(1503);
            }
            if (prescriptionDto.getPrescribedDays() < Constants.ZERO) {
                throw new DataNotAcceptableException(1504);
            }
            Prescription prescription = new Prescription();

            modelMapper.map(prescriptionRequestDto, prescription);
            modelMapper.map(prescriptionDto, prescription);
            prescription.setSignature(signature);
            if (prescriptionDto.getMedicationId() == Constants.MINUS_ONE) {
                prescription.setMedicationId(new Medication(otherMedication.getId()));
                prescription.setBrandName(otherMedication.getBrandName());
                prescription.setClassificationName(otherMedication.getClassificationName());
            }
            prescription.setEndDate(DateUtil.addDate(DateUtil.subtractDates(DateUtil.getCurrentDay(), Constants.ONE),
                prescriptionDto.getPrescribedDays()));
            if (Objects.isNull(prescriptionDto.getId())) {
                prescription.setId(null);
                prescription.setRemainingPrescriptionDays(
                    !Objects.isNull(prescription.getPrescribedDays()) ? prescription.getPrescribedDays()
                    : Constants.ZERO);
                prescription.setPrescriptionFilledDays(Constants.ZERO);
                prescriptionListToCreate.add(prescription);
            } else if (!Objects.isNull(prescriptionDto.getId())) {
                prescriptionListToUpdate.add(prescription);
            }
        }
        savePrescriptions(prescriptionListToCreate, prescriptionListToUpdate, prescriptionRequestDto);
    }
    
    /**
     * <p>
     * This method used to save or update the prescriptions.
     * </p>
     *
     * @param prescriptionListToCreate - Prescription details to create
     * @param prescriptionListToUpdate - Prescripiton details to update
     * @param prescriptionRequestDto - Prescription request data
     */
    private void savePrescriptions(List<Prescription> prescriptionListToCreate,
        List<Prescription> prescriptionListToUpdate, PrescriptionRequestDTO prescriptionRequestDto) {
        if (!prescriptionListToCreate.isEmpty()) {
            addNewPrescriptions(prescriptionListToCreate);
        }
        if (!prescriptionListToUpdate.isEmpty()) {
            updatePrescriptions(prescriptionListToUpdate);
        }
        updatePrescriptionPatientVisit(prescriptionRequestDto);
        updateMedicationPrescribed(prescriptionRequestDto.getPatientTrackId(), Constants.BOOLEAN_TRUE,
            Constants.BOOLEAN_TRUE);
    }

    /**
     * {@inheritDoc}
     */
    public  List<Prescription> getPrescriptionsByPatientTrackId(Long patientTrackId) {
        return prescriptionRepository.findByPatientTrackIdAndIsDeleted(patientTrackId, false);
    }

    /**
     * {@inheritDoc}
     */
    public Map<Long, List<PrescriptionHistory>> getPrescriptionHistoryByPrescriptions(List<Long> prescriptionIds) {
        List<PrescriptionHistory> prescriptionHistories = prescriptionHistoryRepository.getPrescriptionHistories(prescriptionIds);
        Map<Long, List<PrescriptionHistory>> prescriptionHistoryMap = new HashMap<>();
        if (!Objects.isNull(prescriptionHistories)) {
            prescriptionHistories.stream().forEach(prescriptionHistory -> {
                if (!prescriptionHistoryMap.containsKey(prescriptionHistory.getPrescriptionId())) {
                    prescriptionHistoryMap.put(prescriptionHistory.getPrescriptionId(), new ArrayList<>());
                }
                prescriptionHistoryMap.get(prescriptionHistory.getPrescriptionId()).add(prescriptionHistory);
            });
        }
        return prescriptionHistoryMap;
    }

}

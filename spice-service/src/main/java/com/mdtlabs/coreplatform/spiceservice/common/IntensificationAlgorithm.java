package com.mdtlabs.coreplatform.spiceservice.common;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import org.modelmapper.ModelMapper;
import org.modelmapper.convention.MatchingStrategies;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.common.Constants;
import com.mdtlabs.coreplatform.common.exception.DataNotAcceptableException;
import com.mdtlabs.coreplatform.common.logger.Logger;
import com.mdtlabs.coreplatform.common.model.dto.spice.PatientLabTestDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.PatientLabTestResultDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.PrescriptionDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.PrescriptionPredictionDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.RequestDTO;
import com.mdtlabs.coreplatform.common.model.entity.BaseEntity;
import com.mdtlabs.coreplatform.common.model.entity.spice.GlucoseLog;
import com.mdtlabs.coreplatform.common.model.entity.spice.PatientLabTestResult;
import com.mdtlabs.coreplatform.common.model.entity.spice.Prescription;
import com.mdtlabs.coreplatform.common.model.entity.spice.PrescriptionHistory;
import com.mdtlabs.coreplatform.common.util.DateUtil;
import com.mdtlabs.coreplatform.spiceservice.glucoselog.service.GlucoseLogService;
import com.mdtlabs.coreplatform.spiceservice.patientlabtest.service.PatientLabTestService;
import com.mdtlabs.coreplatform.spiceservice.prescription.service.PrescriptionService;

@Service
public class IntensificationAlgorithm {

    @Autowired
    private GlucoseLogService glucoseLogService;

    @Autowired
    private PrescriptionService prescriptionService;
    
    @Autowired
    private PatientLabTestService patientLabTestService;
    
    @Value("${app.labTestIntensificationList}")
    private String labTestIntensificationList;

    ModelMapper mapper = new ModelMapper();

    @Value("${app.prescription-prediction-days}")
    private String predictionDays;

    /**
     * Gets a medication suggestion for patient
     * 
     * @param patientTrackId
     * @return
     */
    public PrescriptionPredictionDTO getMedicationSuggestion(Long patientTrackId) {
        PrescriptionPredictionDTO prescriptionPrediction = null;
        List<GlucoseLog> recentBGLogs = glucoseLogService.getRecentGlucoseLog(patientTrackId);
        List<PrescriptionDTO> prescriptionResults = new ArrayList<>();
        if (!recentBGLogs.isEmpty()) {
            GlucoseLog latestGlucoseLog = recentBGLogs.get(0);
            if ((Constants.RBS.equals(latestGlucoseLog.getGlucoseType()) && 10 < latestGlucoseLog.getGlucoseValue()) || (Constants.FBS.equals(latestGlucoseLog.getGlucoseType()) && 7 < latestGlucoseLog.getGlucoseValue())
                        || (!Objects.isNull(latestGlucoseLog.getHba1c()) && latestGlucoseLog.getHba1c() > 7  )) {

                List<Prescription> prescriptions = prescriptionService.getPrescriptionsByPatientTrackId(patientTrackId);
                if (!Objects.isNull(prescriptions) &&  !prescriptions.isEmpty()) {
                    List<Long> bgPrescriptions = getBGPrescriptions(prescriptions);
                    if (!bgPrescriptions.isEmpty()) {
                        Map<Long, List<PrescriptionHistory>> prescriptionHistories = prescriptionService.getPrescriptionHistoryByPrescriptions(bgPrescriptions);                
                        for (Map.Entry<Long, List<PrescriptionHistory>> entry: prescriptionHistories.entrySet()) {
                            PrescriptionHistory result =  prescriptionHistoryCheck(entry.getValue());
                            if (!Objects.isNull(result)) {
                                prescriptionResults.add(new PrescriptionDTO(result.getMedicationName(), result.getDosageUnitValue(), result.getDosageUnitName(), result.getDosageFrequencyName(), result.getDosageFormName()));
                            } 
                        } 
                        if (!prescriptionResults.isEmpty()) {
                            prescriptionPrediction = new PrescriptionPredictionDTO(recentBGLogs, prescriptionResults); 
                        }
                    }
                }
            }
        }
        return prescriptionPrediction;

    }

    /**
     * Filters bg category prescriptions
     * 
     * @param prescriptions
     * @return
     */
    private List<Long> getBGPrescriptions(List<Prescription> prescriptions) {
        return prescriptions.stream().filter(prescription -> Constants.CATEGORY_DM.equals(prescription.getMedicationId().getCategory().getName())).map(BaseEntity::getId).toList();
    }

    /**
     * Checks a patient have same medication and dosage for long time
     * 
     * @param histories
     * @return PrescriptionHistory
     */
    private PrescriptionHistory prescriptionHistoryCheck(List<PrescriptionHistory> histories) {
        PrescriptionHistory result = null;
        PrescriptionHistory latestHistory = histories.get(0);
        SimpleDateFormat formatter = new SimpleDateFormat("yyyy-MM-dd");
        try {
            Date prescripionEndDate = formatter.parse(formatter.format(latestHistory.getEndDate()));
            if (formatter.parse(formatter.format(new Date())).after(formatter.parse(formatter.format(prescripionEndDate)))) {
                for (PrescriptionHistory history : histories) {
                    if (compareMedications(latestHistory, history)) { // check dosages
                        if (Integer.parseInt(predictionDays) <= (DateUtil.getCalendarDiff(formatter.parse(formatter.format(history.getCreatedAt())), prescripionEndDate) + 1)) {
                            result = history;
                            break;
                        }
                    } else {
                        break;
                    }
                    latestHistory = history;
                }
            }
        } catch (NumberFormatException | ParseException e) {
           Logger.logError(e);
        }
        return result;
    }

    /**
     * Compare two medication's dosage values
     * 
     * @param prescriptionHistoryOne
     * @param prescriptionHistoryTwo
     * @return boolean
     */
    private boolean compareMedications(PrescriptionHistory prescriptionHistoryOne, PrescriptionHistory prescriptionHistoryTwo) {
        boolean value = prescriptionHistoryOne.getDosageFormName().equals(prescriptionHistoryTwo.getDosageFormName()) 
                        && prescriptionHistoryOne.getDosageFrequencyName().equals(prescriptionHistoryTwo.getDosageFrequencyName())                        
                        && prescriptionHistoryOne.getDosageUnitName().equals(prescriptionHistoryTwo.getDosageUnitName())
                        && prescriptionHistoryOne.getDosageUnitValue().equals(prescriptionHistoryTwo.getDosageUnitValue());
        return value;
    }

    /**
     * <p>
     * Get lab test details by requestdata
     * </p>
     * 
     * @param requestData - Contains request dto
     * @return
     */
    public Map<String, List<PatientLabTestDTO>> getIntensificationDetails(RequestDTO requestData) {
        if (Objects.isNull(requestData.getPatientTrackId())) {
            throw new DataNotAcceptableException(1256);
        }
        Map<String, List<PatientLabTestDTO>> intensificationResult = new HashMap<>();
        List<Long> labTestIds = new ArrayList<>();
        List<String> labTestNames = Arrays.asList(labTestIntensificationList.split(Constants.COMMA));
        List<Map<String, Object>> patientLabTests = patientLabTestService.getPatientLabTestWithRecommendation(requestData.getPatientTrackId(), labTestNames,
                Constants.BOOLEAN_FALSE);
        ModelMapper mapper = new ModelMapper();
        mapper.getConfiguration().setMatchingStrategy(MatchingStrategies.STANDARD);
        List<PatientLabTestDTO> patientLabTestDTOs = patientLabTests.stream().map(labTest -> {
            return mapper.map(labTest, PatientLabTestDTO.class);
        }).collect(Collectors.toList());

        validateAndRemoveLabTests(patientLabTestDTOs, Constants.HBA1C);
        validateAndRemoveLabTests(patientLabTestDTOs, Constants.LIPID_PROFILE);
        validateAndRemoveLabTests(patientLabTestDTOs, Constants.RENAL_FUNCTION_TEST);

        patientLabTestDTOs.stream().forEach(patientLabTest -> {
            validateIntensificationCriteria(patientLabTest, intensificationResult, labTestIds);
        });
        Map<Long, List<PatientLabTestResultDTO>> labTestResult = fetchLabTestResult(labTestIds);
        return constructLabTestResult(intensificationResult, labTestResult);
    }

    /**
     * Remove the labTests if criteria does not match
     * @param patientLabTestDTOs - Contains LabTests
     * @param labTestName - Name to check the criteria
     */
    private void validateAndRemoveLabTests(List<PatientLabTestDTO> patientLabTestDTOs, String labTestName) {
        SimpleDateFormat formatter = new SimpleDateFormat("yyyy-MM-dd");
        long labTestCount = patientLabTestDTOs.stream()
            .filter(patientLabTest -> patientLabTest.getLabTestName().equals(labTestName))
            .filter(patientLabTest -> {
                try {
                    return DateUtil.getCalendarDiff(formatter.parse(formatter.format(patientLabTest.getCreatedAt())), formatter.parse(formatter.format(new Date()))) + 1 < Constants.LAB_TEST_INTENSIFICATION_CRITERIA.get(labTestName);
                } catch (ParseException e) {
                    Logger.logError(e);
                }
                return false;
            })
            .count();
        if(labTestCount > 0) {
            patientLabTestDTOs.removeIf(patientLabTest -> patientLabTest.getLabTestName().equals(labTestName));
        }
    }

    /**
     * Validate the data by checking labtest date and return 3 records
     * @param patientLabTest
     * @param intensificationResult
     * @param labTestIds
     */
    private void validateIntensificationCriteria(PatientLabTestDTO patientLabTest, Map<String, List<PatientLabTestDTO>> intensificationResult, List<Long> labTestIds) {
        SimpleDateFormat formatter = new SimpleDateFormat("yyyy-MM-dd");
        String labTestName = patientLabTest.getLabTestName();
        try {   
            Integer dateDiff = DateUtil.getCalendarDiff(formatter.parse(formatter.format(patientLabTest.getCreatedAt())), formatter.parse(formatter.format(new Date()))) + 1;
            if (Objects.isNull(intensificationResult.get(labTestName))) {
                if (dateDiff >= Constants.LAB_TEST_INTENSIFICATION_CRITERIA.get(labTestName)) {
                    intensificationResult.put(labTestName, new ArrayList<>(Arrays.asList(patientLabTest)));
                    labTestIds.add(patientLabTest.getId());
                }
            } else if (intensificationResult.get(labTestName).size() < Constants.THREE) {
                intensificationResult.get(labTestName).add(patientLabTest);
                labTestIds.add(patientLabTest.getId());
            }
        } catch (ParseException e) {
           Logger.logError(e);
        }
    }

    /**
     * To fetch lab test result by labtest ids
     * @param labTestIds
     * @return
     */
    private Map<Long, List<PatientLabTestResultDTO>> fetchLabTestResult(List<Long> labTestIds) {
        Map<Long, List<PatientLabTestResultDTO>> patientLabTestResultMap = new HashMap<>();
        List<PatientLabTestResult> patientLabTestResults = patientLabTestService.getPatientLabTests(labTestIds, Constants.BOOLEAN_FALSE);
        ModelMapper mapper = new ModelMapper();
        mapper.getConfiguration().setMatchingStrategy(MatchingStrategies.STRICT);
        patientLabTestResultMap = patientLabTestResults.stream()
                .map(patientLabTestResult -> mapper.map(patientLabTestResult, PatientLabTestResultDTO.class))
                .collect(Collectors.toList())
                .stream()
                .collect(Collectors.groupingBy(PatientLabTestResultDTO::getPatientLabTestId));
        return patientLabTestResultMap;
    }

    /**
     * Construct lab test result for each lab test.
     * @param intensificationResult
     * @param labTestResult
     */
    private Map<String, List<PatientLabTestDTO>> constructLabTestResult(Map<String, List<PatientLabTestDTO>> intensificationResult, Map<Long, List<PatientLabTestResultDTO>> labTestResult) {
        Map<String, List<PatientLabTestDTO>> labTest = new HashMap<String, List<PatientLabTestDTO>>();
        for (String intensificationResultKey : intensificationResult.keySet()) {
            intensificationResult.get(intensificationResultKey).stream().forEach(result -> {
                if (Objects.nonNull(labTestResult.get(result.getId()))) {
                    result.setLabTestResult(labTestResult.get(result.getId()));
                }
            });
        }
        
        // Get key without space in between them
        intensificationResult.entrySet().stream().forEach(result -> {
            String labTestName = result.getKey().replaceAll(Constants.SPACE, Constants.EMPTY);
            labTest.put(labTestName, result.getValue());
        });
        return labTest;
    }

}

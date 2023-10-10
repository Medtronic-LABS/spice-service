package com.mdtlabs.coreplatform.spiceservice.common;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.common.Constants;
import com.mdtlabs.coreplatform.common.model.dto.spice.PrescriptionDTO;
import com.mdtlabs.coreplatform.common.model.dto.spice.PrescriptionPredictionDTO;
import com.mdtlabs.coreplatform.common.model.entity.BaseEntity;
import com.mdtlabs.coreplatform.common.model.entity.spice.GlucoseLog;
import com.mdtlabs.coreplatform.common.model.entity.spice.Prescription;
import com.mdtlabs.coreplatform.common.model.entity.spice.PrescriptionHistory;
import com.mdtlabs.coreplatform.common.util.DateUtil;
import com.mdtlabs.coreplatform.spiceservice.glucoselog.service.GlucoseLogService;
import com.mdtlabs.coreplatform.spiceservice.prescription.service.PrescriptionService;

@Service
public class IntensificationAlgorithm {

    @Autowired
    private GlucoseLogService glucoseLogService;

    @Autowired
    private PrescriptionService prescriptionService;

    ModelMapper mapper = new ModelMapper();

    // If (RBS>10 mmol/L OR FBS>7 mmol/L OR HbA1c>7%) & (No Prescription change for more than three months)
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

    private List<Long> getBGPrescriptions(List<Prescription> prescriptions) {
        return prescriptions.stream().filter(prescription -> Constants.CATEGORY_BG.equals(prescription.getMedicationId().getCategory().getName())).map(BaseEntity::getId).toList();
    }

    private PrescriptionHistory prescriptionHistoryCheck(List<PrescriptionHistory> histories) {
        PrescriptionHistory result = null;
        PrescriptionHistory temp = histories.get(0);
        Date prescripionEndDate = temp.getEndDate();
        for (PrescriptionHistory history : histories) {
            if (compareMedications(temp, history)) { // check dosages
                if (90 <= DateUtil.getCalendarDiff(history.getCreatedAt(), prescripionEndDate)) {
                    result = history;
                    break;
                } 
            } 
            temp = history;
        }
        return result;
    }

    private boolean compareMedications(PrescriptionHistory prescriptionHistoryOne, PrescriptionHistory prescriptionHistoryTwo) {
        boolean value = prescriptionHistoryOne.getDosageFormName().equals(prescriptionHistoryTwo.getDosageFormName()) 
                        && prescriptionHistoryOne.getDosageFrequencyName().equals(prescriptionHistoryTwo.getDosageFrequencyName())                        
                        && prescriptionHistoryOne.getDosageUnitName().equals(prescriptionHistoryTwo.getDosageUnitName())
                        && prescriptionHistoryOne.getDosageUnitValue().equals(prescriptionHistoryTwo.getDosageUnitValue());
        return value;
    }
     

}

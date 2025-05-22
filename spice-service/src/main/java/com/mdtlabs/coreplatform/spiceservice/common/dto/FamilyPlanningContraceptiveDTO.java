package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.List;

import lombok.Data;

/**
 * <p>
 * This is a DTO class for family planning information.
 * </p>
 *
 * @author Ragul Venkatesan A Created on May 12, 2025.
 */
@Data
public class FamilyPlanningContraceptiveDTO {

    private String id;

    private String clinicalNotes;

    private String patientId;

    private String assessmentName;

    private EncounterDetailsDTO encounter;

    private Contraceptive contraceptive;

    private String patientStatus;

    @Data
    public static class Contraceptive {
        private String occupation;
        private String maritalStatus;
        private String clientType;
        private String postPartum;
        private String combinedOralContraceptive;
        private String otherCombinedOralContraceptive;
        private String progestinOnlyOrals;
        private String otherProgestinOnlyOrals;
        private Integer microlutQuantity;
        private String injectables;
        private String otherInjectables;
        private List<String> iucd;
        private String implants;
        private String otherImplants;
        private String condoms;
        private String emergencyContraceptive;
        private String permanentMethod;
        private String otherPermanentMethod;
    }
}


package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.Data;

/**
 * <p>
 * Mobile-facing diagnosis option that the patient does <b>not</b> currently have
 * confirmed, used to populate the "add new NCD" diagnosis dropdown on the
 * medical-review Symptoms &amp; Adherence screen. It is computed as the master
 * NCD diagnosis set minus the patient's confirmed diagnoses.
 * </p>
 *
 * <p>
 * {@code name} is the English key (also sent back as the confirmed diagnosis when
 * the nurse selects it); {@code cultureValue} is the localized label for the
 * caller's culture (falls back to {@code name} when no translation exists).
 * </p>
 */
@Data
public class UnselectedDiagnosisDTO {

    private String name;

    private String cultureValue;
}

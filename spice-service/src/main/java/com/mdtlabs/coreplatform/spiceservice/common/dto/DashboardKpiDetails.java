package com.mdtlabs.coreplatform.spiceservice.common.dto;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * <p>
 * The {@code /screening/dashboard-count} response for HE and both TeleCounsellor roles (UHIS-4064): only the
 * {@code kpis} cards, without the patient counts of {@link DashboardDetails}, which every other role still gets.
 * </p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class DashboardKpiDetails {

    /**
     * The dashboard cards with their English and Bangla labels (UHIS-3838). For HE and the TeleCounsellors, the
     * nine Tele Support KPIs. For Nurse, CHCP and SK ({@link DashboardDetails}), Follow-up, Registered and the three
     * diagnosis counts first, then the nine Tele Support KPIs. Filled for roles flagged {@code role.is_tele_support} (and
     * for HE and the TeleCounsellors), {@code null} for every other role.
     */
    private List<DashboardKpiDTO> kpis;
}

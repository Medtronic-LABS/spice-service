package com.mdtlabs.coreplatform.spiceservice.common.enumeration;

import com.mdtlabs.coreplatform.spiceservice.common.dto.DashboardKpiDTO;

/**
 * The KPI cards listed in the {@code kpis} array of {@code /screening/dashboard-count}, in display order, with
 * the key the app matches on and the English and Bangla labels it shows (UHIS-3838).
 * <p>
 * The key is part of the mobile contract: never rename one once an app release reads it.
 * </p>
 */
public enum DashboardKpi {

    // Dashboard counts that are also top-level fields of the response, labelled as on the app's cards.
    MEDICAL_REVIEW("medical_review", "Follow-up", "ফলো-আপ"),
    REGISTERED("registered", "Registered", "নিবন্ধিত"),
    HYPERTENSION_ONLY("hypertension_only", "Hypertension", "উচ্চ রক্তচাপ"),
    DIABETES_ONLY("diabetes_only", "Diabetes", "ডায়াবেটিস"),
    HYPERTENSION_AND_DIABETES("hypertension_and_diabetes", "Both (HTN and DM)", "উভয় (উচ্চ রক্তচাপ এবং ডায়াবেটিস)"),

    // The Tele Support KPIs from cfr-service.
    TOTAL_CALLS("total_calls", "Total Calls", "মোট কল"),
    SUCCESSFUL_CALLS("successful_calls", "Successful Calls", "সফল কল"),
    UNSUCCESSFUL_CALLS("unsuccessful_calls", "Unsuccessful Calls", "ব্যর্থ কল"),
    AGREED_TO_VISIT_UHC("agreed_to_visit_uhc", "Agreed to Visit UHC", "উপজেলা স্বাস্থ্য কমপ্লেক্সে যেতে রাজি"),
    NOT_AGREED_TO_VISIT_UHC("not_agreed_to_visit_uhc", "Not Agreed to Visit UHC",
            "উপজেলা স্বাস্থ্য কমপ্লেক্সে যেতে রাজি নয়"),
    CURRENT_TELE_L2C("current_tele_l2c", "Current Tele L2C", "বর্তমান টেলি L2C"),
    TOTAL_TELE_L2C("total_tele_l2c", "Total Tele L2C", "মোট টেলি L2C"),
    AVERAGE_CALL_DURATION("average_call_duration", "Average Call Duration", "গড় কলের সময়কাল"),
    AVERAGE_CALLS_PER_DAY("average_calls_per_day", "Average Calls per Day", "প্রতিদিন গড় কল");

    private final String key;

    private final String en;

    private final String bn;

    DashboardKpi(String key, String en, String bn) {
        this.key = key;
        this.en = en;
        this.bn = bn;
    }

    public String getKey() {
        return key;
    }

    public String getEn() {
        return en;
    }

    public String getBn() {
        return bn;
    }

    /**
     * @param value the KPI's value as shown; {@code null} means it could not be calculated, which is not the
     *              same as {@code "0"}
     * @return this KPI's card with the given value
     */
    public DashboardKpiDTO withValue(String value) {
        return new DashboardKpiDTO(key, en, bn, value);
    }
}

package com.mdtlabs.coreplatform.spiceservice.patient.service;

/**
 * Ambient per-request {@link PatientStatusBatch}, set only around AssessmentServiceImpl's
 * assessment-creation flow. PatientStatusServiceImpl checks this before querying the database so
 * every patientStatusService call made within one assessment submission - including the ones made
 * indirectly through FollowUpServiceImpl - shares a single load and a single save (UHIS-2713).
 * Any caller outside that flow sees no context here and behaves exactly as before.
 *
 * <p>Callers that set this context MUST clear it in a {@code finally} block, matching this
 * codebase's existing {@code UserContextHolder}/{@code UserSelectedTenantContextHolder} pattern.
 */
public final class PatientStatusBatchContextHolder {

    private static final ThreadLocal<PatientStatusBatch> CONTEXT = new ThreadLocal<>();

    private PatientStatusBatchContextHolder() {
    }

    public static void set(PatientStatusBatch batch) {
        CONTEXT.set(batch);
    }

    public static PatientStatusBatch get() {
        return CONTEXT.get();
    }

    public static void clear() {
        CONTEXT.remove();
    }
}

package com.mdtlabs.coreplatform.spiceservice.patient.service;

import com.mdtlabs.coreplatform.commonservice.common.model.entity.PatientStatus;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Every active patient_status row for one member, loaded once per assessment-submission request
 * so the several branches that read/write patient_status during a single assessment share one
 * load and one save instead of each doing their own repository round trip (UHIS-2713).
 *
 * <p>The load itself is lazy ({@link #isLoaded()}/{@link #load(List)}): most assessment types
 * (e.g. eye care, cataract) never touch patient_status at all, and a batch for those must not add
 * a database read that didn't happen before this change. {@code PatientStatusServiceImpl}
 * populates it on first actual use within the request, not up front.
 */
public class PatientStatusBatch {

    private final String memberId;
    private List<PatientStatus> all;
    private final Set<PatientStatus> dirty = Collections.newSetFromMap(new IdentityHashMap<>());

    /** A batch not yet backed by a repository read - use when the assessment type touching patient_status isn't known yet. */
    public PatientStatusBatch(String memberId) {
        this.memberId = memberId;
    }

    /** A batch already backed by repository rows, e.g. in tests that don't need to exercise the lazy load. */
    public PatientStatusBatch(String memberId, List<PatientStatus> all) {
        this.memberId = memberId;
        this.all = new ArrayList<>(all);
    }

    public String getMemberId() {
        return memberId;
    }

    public boolean isLoaded() {
        return Objects.nonNull(all);
    }

    public void load(List<PatientStatus> rows) {
        this.all = new ArrayList<>(rows);
    }

    /** Read-only view - mutate rows via {@link #add} or by changing the entity itself, never this list. */
    public List<PatientStatus> getAll() {
        return Collections.unmodifiableList(all);
    }

    public void add(PatientStatus patientStatus) {
        all.add(patientStatus);
    }

    public void markDirty(PatientStatus patientStatus) {
        dirty.add(patientStatus);
    }

    /** Read-only view - mutate via {@link #markDirty}, never this set. */
    public Set<PatientStatus> getDirty() {
        return Collections.unmodifiableSet(dirty);
    }
}

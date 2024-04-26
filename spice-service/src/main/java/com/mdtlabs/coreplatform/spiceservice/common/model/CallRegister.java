package com.mdtlabs.coreplatform.spiceservice.common.model;

import java.util.Date;
import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.Data;

import com.mdtlabs.coreplatform.commonservice.common.model.entity.BaseEntity;
import com.mdtlabs.coreplatform.spiceservice.common.FieldConstants;
import com.mdtlabs.coreplatform.spiceservice.common.TableConstants;
import com.mdtlabs.coreplatform.spiceservice.common.enumeration.AppointmentType;

/**
 * <p>
 * This is a entity class for Call Register.
 * </p>
 *
 * @author Yogeshwaran mohan Created on Mar 26, 2024.
 */
@Data
@Entity
@Table(name = TableConstants.CALL_REGISTER)
public class CallRegister extends BaseEntity {

    @Column(name = FieldConstants.PATIENT_STATUS)
    private String patientStatus;

    @Column(name = FieldConstants.REASON)
    private String reason;

    @Column(name = FieldConstants.HOUSEHOLD_ID)
    private String householdId;

    @Column(name = FieldConstants.MEMBER_ID)
    private String memberId;

    @Column(name = FieldConstants.NEXT_VISIT_DATE)
    private Date nextVisitDate;

    @Enumerated(EnumType.STRING)
    @Column(name = FieldConstants.TYPE)
    private AppointmentType type;

    @Column(name = FieldConstants.REFERRED_SITE_ID)
    private String referredSiteId;

    @Column(name = FieldConstants.ASSESSMENT_ID)
    private String assessmentId;

    @Column(name = FieldConstants.PATIENT_ID)
    private String patientId;

    @Column(name = FieldConstants.TOTAL_CALLS)
    private int totalCalls = 3;

    @Column(name = FieldConstants.REMAINING_CALLS)
    private int remainingCalls = 0;

    @Column(name = FieldConstants.ATTEMPT)
    private int attempt = 0;

    @Column(name = FieldConstants.LAST_CALL_DATE)
    private Date lastCallDate;

    @Column(name = FieldConstants.LAST_CALL_STATUS)
    private String lastCallStatus;

    @Column(name = FieldConstants.NEXT_CALL_DATE)
    private Date nextCallDate;

    @Column(name = FieldConstants.VILLAGE_ID)
    private Long villageId;

    @OneToMany(mappedBy = FieldConstants.CALL_REGISTER, cascade = CascadeType.ALL)
    private List<CallRegisterDetails> callRegisterDetails;

}

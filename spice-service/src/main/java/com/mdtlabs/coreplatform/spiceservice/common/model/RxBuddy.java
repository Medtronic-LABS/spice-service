package com.mdtlabs.coreplatform.spiceservice.common.model;

import java.util.Date;
import java.util.List;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import lombok.Data;
import lombok.EqualsAndHashCode;

import com.mdtlabs.coreplatform.commonservice.common.model.entity.BaseEntity;
import com.mdtlabs.coreplatform.spiceservice.common.FieldConstants;
import com.mdtlabs.coreplatform.spiceservice.common.TableConstants;

/**
 * <p>
 * This is a entity class for RxBuddy.
 * </p>
 *
 * @author John Kennedy A Created on Apr 04, 2025.
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Entity
@Table(name = TableConstants.RX_BUDDY)
public class RxBuddy extends BaseEntity {

    private static final long serialVersionUID = 1L;

    @Column(name = FieldConstants.NAME)
    private String name;

    @Column(name = FieldConstants.RELATIONSHIP)
    private String relationship;

    @Column(name = FieldConstants.OTHER_RELATIONSHIP)
    private String otherRelationship;

    @Column(name = FieldConstants.PHONE_NUMBER)
    private String phoneNumber;

    @Column(name = FieldConstants.MEMBER_ID)
    private String memberId;

    @Column(name = FieldConstants.PATIENT_MEMBER_ID)
    private String patientMemberId;

    @Column(name = FieldConstants.HOUSEHOLD_ID)
    private String householdId;

    @Column(name = FieldConstants.VILLAGE_ID)
    private String villageId;

    @Column(name = FieldConstants.IS_MONITOR_SHEET_PROVIDED)
    private Boolean isMonitorSheetProvided;

    @Column(name = FieldConstants.NEXT_VISIT_DATE)
    private Date nextVisitDate;

    @Column(name = FieldConstants.TYPE)
    private String type;

    @Column(name = FieldConstants.LATITUDE)
    private Double latitude;

    @Column(name = FieldConstants.LONGITUDE)
    private Double longitude;

    @Column(name = FieldConstants.FOLLOWUP_ID)
    private Long followUpId;

    @OneToMany
    @JoinColumn(name = FieldConstants.RX_BUDDY_ID)
    private List<RxBuddyFollowUp> followUps;

}

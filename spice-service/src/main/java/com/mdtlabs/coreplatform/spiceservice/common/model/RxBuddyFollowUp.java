package com.mdtlabs.coreplatform.spiceservice.common.model;

import java.util.Date;
import java.util.List;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import lombok.Data;
import lombok.EqualsAndHashCode;

import com.mdtlabs.coreplatform.commonservice.common.model.entity.BaseEntity;
import com.mdtlabs.coreplatform.spiceservice.common.FieldConstants;
import com.mdtlabs.coreplatform.spiceservice.common.TableConstants;

/**
 * <p>
 * This is a entity class for RxBuddyFollowUp.
 * </p>
 *
 * @author John Kennedy A Created on Apr 04, 2025.
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Entity
@Table(name = TableConstants.RX_BUDDY_FOLLOW_UP)
public class RxBuddyFollowUp extends BaseEntity {

    private static final long serialVersionUID = 1L;

    @Column(name = FieldConstants.RX_BUDDY_ID)
    private Long rxBuddyId;

    @Column(name = FieldConstants.MONITOR_SHEET)
    private List<Date> monitoringSheet;

    @Column(name = FieldConstants.IS_SYMPTOMS_GETTING_WORSE)
    private Boolean isSymptomsGettingWorse;

    @Column(name = FieldConstants.HAD_REACTION_TO_YOUR_MEDICATIONS)
    private Boolean hadReactionToYourMedications;

    @Column(name = FieldConstants.LATITUDE)
    private Double latitude;

    @Column(name = FieldConstants.LONGITUDE)
    private Double longitude;

    @Column(name = FieldConstants.FOLLOWUP_ID)
    private Long followUpId;

    @Column(name = FieldConstants.NEXT_VISIT_DATE)
    private Date nextVisitDate;

}

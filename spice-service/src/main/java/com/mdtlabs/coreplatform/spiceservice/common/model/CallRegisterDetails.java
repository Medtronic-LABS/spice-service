package com.mdtlabs.coreplatform.spiceservice.common.model;

import java.util.Date;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Data;

import com.mdtlabs.coreplatform.commonservice.common.model.entity.BaseEntity;
import com.mdtlabs.coreplatform.spiceservice.common.FieldConstants;
import com.mdtlabs.coreplatform.spiceservice.common.TableConstants;
import com.mdtlabs.coreplatform.spiceservice.common.enumeration.CallResult;
import com.mdtlabs.coreplatform.spiceservice.common.enumeration.SuccessFulReason;
import com.mdtlabs.coreplatform.spiceservice.common.enumeration.UnSuccessFulReason;

/**
 * <p>
 * This is a entity class for Call Register Details.
 * </p>
 *
 * @author Yogeshwaran mohan Created on Mar 26, 2024.
 */
@Data
@Entity
@Table(name = TableConstants.CALL_REGISTER_DETAILS)
public class CallRegisterDetails  extends BaseEntity {

    @Column(name= FieldConstants.CALL_DATE)
    private Date callDate;

    @Column(name = FieldConstants.CALL_DURATION)
    private int callDuration;

    @Enumerated(EnumType.STRING)
    @Column(name = FieldConstants.CALL_RESULT)
    private CallResult callResult;

    @Enumerated(EnumType.STRING)
    @Column(name = FieldConstants.UNSUCCESSFUL_REASON)
    private UnSuccessFulReason unSuccessFulReason;

    @Enumerated(EnumType.STRING)
    @Column(name = FieldConstants.SUCCESSFUL_REASON)
    private SuccessFulReason successFulReason;

    @Column(name = FieldConstants.START_TIME)
    private Date startTime;

    @Column(name = FieldConstants.END_TIME)
    private Date endTime;

    @OneToOne(cascade = CascadeType.ALL)
    @JoinColumn(name = FieldConstants.CALL_REGISTER_ID)
    private CallRegister callRegister;

    @Column(name = FieldConstants.LATITUDE)
    private String latitude;

    @Column(name = FieldConstants.LONGITUDE)
    private String longitude;


}

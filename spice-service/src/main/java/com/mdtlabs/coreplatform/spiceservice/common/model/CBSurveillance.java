package com.mdtlabs.coreplatform.spiceservice.common.model;

import com.mdtlabs.coreplatform.commonservice.common.FieldConstants;
import com.mdtlabs.coreplatform.commonservice.common.TableConstants;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.BaseEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Entity
@AllArgsConstructor
@NoArgsConstructor
@Table(name = TableConstants.TABLE_CBSURVEILLANCE)
public class CBSurveillance extends BaseEntity {

    @Column(name = FieldConstants.MEMBER_ID)
    private String memberId;

    @Column(name = FieldConstants.VILLAGE_ID)
    private Long villageId;

    @Column(name = FieldConstants.NOTIFIABLE_CONDITIONS)
    private List<String> notifiableConditions;

    @Column(name = FieldConstants.CHW_ID)
    private Long chwId;

    @Column(name = FieldConstants.PEER_SUPERVISOR_ID, nullable = false)
    private Long peerSupervisorId;

    @Column(name = FieldConstants.IS_VIEWED, nullable = false)
    private boolean isViewed;

    @Column(name = FieldConstants.OTHER_NOTIFIABLE_CONDITIONS)
    private String otherNotifiableConditions;

}

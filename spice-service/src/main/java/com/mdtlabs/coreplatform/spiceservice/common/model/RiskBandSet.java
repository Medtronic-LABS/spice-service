package com.mdtlabs.coreplatform.spiceservice.common.model;

import java.util.Map;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import com.mdtlabs.coreplatform.commonservice.common.model.entity.BaseEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * UHIS-3413: the named thresholds of one risk domain (blood pressure, glucose), one row per domain. Both the server's
 * risk calculation and the handset read them; a value that is missing or invalid falls back to the value the code had
 * before the thresholds became configurable.
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Entity
@Table(name = "risk_band_set")
public class RiskBandSet extends BaseEntity {

    @Column(name = "domain")
    private String domain;

    // Stored as jsonb by Hibernate (Jackson), never Java-serialized.
    @SuppressWarnings("java:S1948")
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "thresholds", columnDefinition = "jsonb")
    private Map<String, Object> thresholds;

    @Column(name = "version")
    private Integer version;
}

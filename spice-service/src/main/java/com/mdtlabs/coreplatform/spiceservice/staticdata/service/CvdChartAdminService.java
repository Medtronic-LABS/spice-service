package com.mdtlabs.coreplatform.spiceservice.staticdata.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.spiceservice.common.ConfigVersionService;
import com.mdtlabs.coreplatform.spiceservice.common.model.RiskAlgorithm;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.RiskAlgorithmRepository;

/**
 * UHIS-3415: admin read and save of the heart-disease (CVD) risk chart, a {@code risk_algorithm} row per country that
 * the handset already receives. A save may change the score and the risk level in a cell, never the bands or which cells
 * exist ({@link CvdChartValidator}). Access, audit and write order follow {@link ClinicalFormAdminService}: SUPER_ADMIN or
 * a super user only; the Hibernate listener audits the save, which is the history of the change; save then
 * {@link ConfigVersionService#bump()}; a save that changes nothing does neither. An approval step for risk changes is not
 * decided yet; until it is, a save takes effect at once.
 */
@Service
public class CvdChartAdminService {

    private static final int NOT_FOUND = 23200;

    private final RiskAlgorithmRepository repository;
    private final ConfigVersionService configVersionService;

    public CvdChartAdminService(RiskAlgorithmRepository repository, ConfigVersionService configVersionService) {
        this.repository = repository;
        this.configVersionService = configVersionService;
    }

    /** One entry per chart row: its id, country and the chart itself. */
    public List<Map<String, Object>> list() {
        MenuAdminService.requireAdmin();
        List<Map<String, Object>> out = new ArrayList<>();
        for (RiskAlgorithm row : repository.findByIsDeletedFalseAndIsActiveTrue()) {
            out.add(toDto(row));
        }
        return out;
    }

    public Map<String, Object> update(Long id, Map<String, Object> chart) {
        MenuAdminService.requireAdmin();
        if (Objects.isNull(chart)) {
            throw new BadRequestException(CvdChartValidator.INVALID_CHART, "No chart was sent");
        }
        RiskAlgorithm row = repository.findByIsDeletedFalseAndIsActiveTrue().stream()
                .filter(candidate -> Objects.equals(candidate.getId(), id)).findFirst()
                .orElseThrow(() -> new DataNotFoundException(NOT_FOUND, "No CVD chart with id " + id));
        Map<String, Object> checked = CvdChartValidator.validate(row.getCvdRiskAlgorithm(), chart);
        if (!sameChart(row.getCvdRiskAlgorithm(), checked)) {
            row.setCvdRiskAlgorithm(checked);
            repository.save(row);
            configVersionService.bump();
        }
        return toDto(row);
    }

    private static Map<String, Object> toDto(RiskAlgorithm row) {
        Map<String, Object> dto = new LinkedHashMap<>();
        dto.put("id", row.getId());
        dto.put("countryId", row.getCountryId());
        dto.put("chart", row.getCvdRiskAlgorithm());
        return dto;
    }

    /** Equal by content; the validator keeps each score in the stored type, so "24" and 24 cannot differ here. */
    private static boolean sameChart(Map<String, Object> stored, Map<String, Object> edited) {
        return Objects.equals(normalise(stored), normalise(edited));
    }

    private static Object normalise(Object value) {
        if (value instanceof Map<?, ?> map) {
            Map<String, Object> out = new LinkedHashMap<>();
            map.forEach((key, item) -> out.put(String.valueOf(key), normalise(item)));
            return out;
        }
        if (value instanceof List<?> list) {
            List<Object> out = new ArrayList<>();
            list.forEach(item -> out.add(normalise(item)));
            return out;
        }
        return value;
    }
}

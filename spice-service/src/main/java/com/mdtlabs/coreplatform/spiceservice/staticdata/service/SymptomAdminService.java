package com.mdtlabs.coreplatform.spiceservice.staticdata.service;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Culture;
import com.mdtlabs.coreplatform.spiceservice.common.ConfigVersionService;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MetaCategoryDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.SymptomEditDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.SymptomValueDTO;
import com.mdtlabs.coreplatform.spiceservice.common.model.Symptom;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.CultureRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.SymptomRepository;

/**
 * UHIS-3249: admin edit of a symptom's per-language label and order. Nothing else: the server's risk and assessment
 * logic compares a symptom's {@code name} to fixed strings and the symptoms drive referral and risk decisions, so
 * the name cannot change, and a symptom is neither added nor switched off here.
 * <p>
 * Access, audit and write order follow {@link MenuAdminService}: SUPER_ADMIN or a super user only; the Hibernate
 * listener audits the save; save then {@link ConfigVersionService#bump()} (the symptoms reach the handset through the
 * cached {@code meta} data, which the bump evicts); a write that changes nothing does neither.
 */
@Service
public class SymptomAdminService {

    private static final int BAD_REQUEST = 23200;

    private final SymptomRepository symptomRepository;
    private final CultureRepository cultureRepository;
    private final ConfigVersionService configVersionService;

    public SymptomAdminService(SymptomRepository symptomRepository, CultureRepository cultureRepository,
                               ConfigVersionService configVersionService) {
        this.symptomRepository = symptomRepository;
        this.cultureRepository = cultureRepository;
        this.configVersionService = configVersionService;
    }

    /** Symptom groups ({@code type}) with how many symptoms each has. */
    public List<MetaCategoryDTO> types() {
        MenuAdminService.requireAdmin();
        Map<String, Long> counts = symptomRepository.findByIsDeletedFalseAndIsActiveTrue().stream()
                .filter(symptom -> Objects.nonNull(symptom.getType()))
                .collect(Collectors.groupingBy(Symptom::getType, TreeMap::new, Collectors.counting()));
        return counts.entrySet().stream()
                .map(entry -> new MetaCategoryDTO(entry.getKey(), entry.getValue(), entry.getValue()))
                .toList();
    }

    public List<SymptomValueDTO> values(String type) {
        MenuAdminService.requireAdmin();
        List<SymptomValueDTO> rows = symptomRepository.findByIsDeletedFalseAndIsActiveTrue().stream()
                .filter(symptom -> type.equals(symptom.getType()))
                .sorted(Comparator.comparing(Symptom::getDisplayOrder, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(Symptom::getId))
                .map(SymptomAdminService::toDto)
                .toList();
        if (rows.isEmpty()) {
            throw new DataNotFoundException(BAD_REQUEST, "No symptoms of type " + type);
        }
        return rows;
    }

    public SymptomValueDTO update(Long id, SymptomEditDTO request) {
        MenuAdminService.requireAdmin();
        Symptom symptom = symptomRepository.findById(id).filter(found -> !found.isDeleted())
                .orElseThrow(() -> new DataNotFoundException(BAD_REQUEST, "No symptom with id " + id));
        checkLabels(request.getDisplayValues());

        boolean changed = false;
        if (Objects.nonNull(request.getDisplayOrder()) && !request.getDisplayOrder().equals(symptom.getDisplayOrder())) {
            symptom.setDisplayOrder(request.getDisplayOrder());
            changed = true;
        }
        if (Objects.nonNull(request.getDisplayValues()) && !request.getDisplayValues().equals(
                Objects.requireNonNullElse(symptom.getDisplayValues(), Map.of()))) {
            symptom.setDisplayValues(request.getDisplayValues());
            changed = true;
        }
        if (!changed) {
            return toDto(symptom);
        }
        Symptom saved = symptomRepository.save(symptom);
        configVersionService.bump();
        return toDto(saved);
    }

    private void checkLabels(Map<String, String> labels) {
        if (Objects.isNull(labels)) {
            return;
        }
        Set<String> cultureCodes = cultureRepository.findByIsDeletedFalseAndIsActiveTrue().stream()
                .map(Culture::getCode).collect(Collectors.toSet());
        labels.forEach((code, label) -> {
            if (!cultureCodes.contains(code)) {
                throw new BadRequestException(BAD_REQUEST, "Unknown culture code " + code + ". Known: " + cultureCodes);
            }
            if (Objects.isNull(label) || label.isBlank()) {
                throw new BadRequestException(BAD_REQUEST, "Empty " + code + " label");
            }
        });
    }

    private static SymptomValueDTO toDto(Symptom symptom) {
        SymptomValueDTO dto = new SymptomValueDTO();
        dto.setId(symptom.getId());
        dto.setType(symptom.getType());
        dto.setName(symptom.getName());
        dto.setValue(symptom.getValue());
        dto.setDisplayOrder(symptom.getDisplayOrder());
        dto.setDisplayValues(symptom.getDisplayValues());
        return dto;
    }
}

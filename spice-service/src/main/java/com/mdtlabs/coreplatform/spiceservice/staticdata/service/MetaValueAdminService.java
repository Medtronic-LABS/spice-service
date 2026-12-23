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
import com.mdtlabs.coreplatform.spiceservice.common.dto.MetaValueDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MetaValueRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.model.Meta;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.CultureRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.MetaRepository;

/**
 * UHIS-3247: admin write path for the {@code meta} table. An admin adds values inside an existing category, edits
 * their label, order and per-language labels, and deactivates them. Nothing is deleted, because records refer to
 * {@code value}, and a new category needs an app code change (the app switches on the category name).
 * <p>
 * Access, audit and write order follow {@link MenuAdminService}: SUPER_ADMIN or a super user only, checked in code;
 * the Hibernate listener audits the JPA save; the save commits before {@link ConfigVersionService#bump()}, so the
 * method is deliberately not {@code @Transactional}; a write that changes nothing does not save or bump.
 */
@Service
public class MetaValueAdminService {

    private static final int BAD_REQUEST = 23200;

    private final MetaRepository metaRepository;
    private final CultureRepository cultureRepository;
    private final ConfigVersionService configVersionService;

    public MetaValueAdminService(MetaRepository metaRepository, CultureRepository cultureRepository,
                                 ConfigVersionService configVersionService) {
        this.metaRepository = metaRepository;
        this.cultureRepository = cultureRepository;
        this.configVersionService = configVersionService;
    }

    public List<MetaCategoryDTO> categories() {
        MenuAdminService.requireAdmin();
        Map<String, long[]> counts = new TreeMap<>();
        for (Meta meta : metaRepository.findByCategoryIsNotNullAndIsDeletedFalse()) {
            long[] count = counts.computeIfAbsent(meta.getCategory(), key -> new long[2]);
            count[0]++;
            if (meta.isActive()) {
                count[1]++;
            }
        }
        return counts.entrySet().stream()
                .map(entry -> new MetaCategoryDTO(entry.getKey(), entry.getValue()[0], entry.getValue()[1]))
                .toList();
    }

    public List<MetaValueDTO> values(String category) {
        MenuAdminService.requireAdmin();
        List<Meta> rows = metaRepository.findByCategoryAndIsDeletedFalseOrderByDisplayOrderAscIdAsc(category);
        if (rows.isEmpty()) {
            throw new DataNotFoundException(BAD_REQUEST, "No list values in category " + category);
        }
        return rows.stream().map(MetaValueAdminService::toDto).toList();
    }

    public MetaValueDTO create(MetaValueRequestDTO request) {
        MenuAdminService.requireAdmin();
        if (isBlank(request.getCategory()) || isBlank(request.getValue())) {
            throw new BadRequestException(BAD_REQUEST, "category and value are required to add a list value");
        }
        List<Meta> siblings = metaRepository.findByCategoryAndIsDeletedFalseOrderByDisplayOrderAscIdAsc(request.getCategory());
        if (siblings.isEmpty()) {
            throw new BadRequestException(BAD_REQUEST, "Unknown category " + request.getCategory()
                    + ": values can only be added to an existing category, a new category needs an app change");
        }
        if (siblings.stream().anyMatch(sibling -> request.getValue().equals(sibling.getValue()))) {
            throw new BadRequestException(BAD_REQUEST, "Value " + request.getValue() + " already exists in " + request.getCategory());
        }
        checkLabels(request.getDisplayValues());

        Meta template = siblings.get(0);
        Meta meta = new Meta();
        meta.setCategory(request.getCategory());
        meta.setValue(request.getValue());
        meta.setName(request.getName().trim());
        meta.setType(template.getType());
        meta.setAppTypes(template.getAppTypes());
        meta.setDisplayOrder(Objects.nonNull(request.getDisplayOrder()) ? request.getDisplayOrder()
                : siblings.stream().map(Meta::getDisplayOrder).filter(Objects::nonNull).max(Comparator.naturalOrder()).orElse(0) + 1);
        meta.setDisplayValues(request.getDisplayValues());
        meta.setActive(!Boolean.FALSE.equals(request.getActive()));
        Meta saved = metaRepository.save(meta);
        configVersionService.bump();
        return toDto(saved);
    }

    public MetaValueDTO update(Long id, MetaValueRequestDTO request) {
        MenuAdminService.requireAdmin();
        Meta meta = metaRepository.findById(id).filter(found -> !found.isDeleted() && Objects.nonNull(found.getCategory()))
                .orElseThrow(() -> new DataNotFoundException(BAD_REQUEST, "No list value with id " + id));
        checkLabels(request.getDisplayValues());

        boolean changed = false;
        String name = request.getName().trim();
        if (!name.equals(meta.getName())) {
            meta.setName(name);
            changed = true;
        }
        if (Objects.nonNull(request.getDisplayOrder()) && !request.getDisplayOrder().equals(meta.getDisplayOrder())) {
            meta.setDisplayOrder(request.getDisplayOrder());
            changed = true;
        }
        if (Objects.nonNull(request.getActive()) && request.getActive().booleanValue() != meta.isActive()) {
            meta.setActive(request.getActive());
            changed = true;
        }
        if (Objects.nonNull(request.getDisplayValues()) && !request.getDisplayValues().equals(
                Objects.requireNonNullElse(meta.getDisplayValues(), Map.of()))) {
            meta.setDisplayValues(request.getDisplayValues());
            changed = true;
        }
        if (!changed) {
            return toDto(meta);
        }
        Meta saved = metaRepository.save(meta);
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
            if (isBlank(label)) {
                throw new BadRequestException(BAD_REQUEST, "Empty " + code + " label");
            }
        });
    }

    private static boolean isBlank(String text) {
        return Objects.isNull(text) || text.isBlank();
    }

    private static MetaValueDTO toDto(Meta meta) {
        MetaValueDTO dto = new MetaValueDTO();
        dto.setId(meta.getId());
        dto.setCategory(meta.getCategory());
        dto.setName(meta.getName());
        dto.setValue(meta.getValue());
        dto.setDisplayOrder(meta.getDisplayOrder());
        dto.setActive(meta.isActive());
        dto.setDisplayValues(meta.getDisplayValues());
        return dto;
    }
}

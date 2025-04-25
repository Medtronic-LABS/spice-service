package com.mdtlabs.coreplatform.spiceservice.rxbuddy.mapper;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.mdtlabs.coreplatform.spiceservice.common.dto.RxBuddyDTO;
import com.mdtlabs.coreplatform.spiceservice.common.model.RxBuddy;
import com.mdtlabs.coreplatform.spiceservice.common.model.RxBuddyFollowUp;

/**
 * Mapper class for converting between {@link RxBuddy} entity and {@link RxBuddyDTO}.
 * <p>
 * This class provides utility methods to map RxBuddy domain models to their corresponding DTO representations
 * and vice versa. It handles nested structures such as registry details and follow-ups.
 * </p>
 *
 * Used primarily by services to encapsulate mapping logic and reduce redundancy.
 * </p>
 *
 * @author John Kennedy A
 * Created on Apr 04, 2025.
 */
@Component
public class RxBuddyMapper {
    public RxBuddyDTO toDto(RxBuddy entity) {
        if (entity == null) {
            return null;
        }
        RxBuddyDTO dto = new RxBuddyDTO();
        dto.setId(entity.getId());
        dto.setPatientMemberId(entity.getPatientMemberId());
        dto.setVillageId(entity.getVillageId());
        dto.setHouseholdId(entity.getHouseholdId());
        dto.setType(entity.getType());
        dto.setIsActive(entity.isActive());
        if (!Objects.isNull(entity.getRelationship()) || !Objects.isNull(entity.getName()) || !Objects.isNull(entity.getPhoneNumber())) {
            RxBuddyDTO.RegistryDTO registry = new RxBuddyDTO.RegistryDTO();
            registry.setRelationShip(entity.getRelationship());
            registry.setOtherRelationship(entity.getOtherRelationship());
            registry.setIsMonitorSheetProvided(entity.getIsMonitorSheetProvided());
            registry.setHouseholdMemberId(entity.getMemberId());
            registry.setLatitude(entity.getLatitude());
            registry.setLongitude(entity.getLongitude());
            registry.setFollowUpId(entity.getFollowUpId());
            if (!Objects.isNull(entity.getName()) || !Objects.isNull(entity.getPhoneNumber())) {
                RxBuddyDTO.RxBuddyDetailsDTO details = new RxBuddyDTO.RxBuddyDetailsDTO();
                details.setName(entity.getName());
                details.setPhoneNumber(entity.getPhoneNumber());
                registry.setRxBuddyDetails(details);
            }
            dto.setRegistry(registry);
        }

        if (!Objects.isNull(entity.getFollowUps()) && !entity.getFollowUps().isEmpty()) {
            List<RxBuddyDTO.FollowUpDTO> followUpDTOs = entity.getFollowUps().stream()
                    .map(this::mapToFollowUpDTO)
                    .collect(Collectors.toList());
            dto.setFollowUps(followUpDTOs);
        }
        return dto;
    }

    private RxBuddyDTO.FollowUpDTO mapToFollowUpDTO(RxBuddyFollowUp followUp) {
        RxBuddyDTO.FollowUpDTO dto = new RxBuddyDTO.FollowUpDTO();
        dto.setId(followUp.getId());
        dto.setMonitoringSheet(followUp.getMonitoringSheet()); // Ensure it's a List<Date>
        dto.setIsSymptomsGettingWorse(followUp.getIsSymptomsGettingWorse());
        dto.setHadReactionToYourMedications(followUp.getHadReactionToYourMedications());
        dto.setLatitude(followUp.getLatitude());
        dto.setLongitude(followUp.getLongitude());
        dto.setFollowUpId(followUp.getFollowUpId());
        return dto;
    }

    public RxBuddy toEntity(RxBuddyDTO dto) {
        if (Objects.isNull(dto)) return null;
        RxBuddy entity = new RxBuddy();
        entity.setId(dto.getId());
        entity.setPatientMemberId(dto.getPatientMemberId());
        entity.setVillageId(dto.getVillageId());
        entity.setHouseholdId(dto.getHouseholdId());
        entity.setType(dto.getType());

        if (!Objects.isNull(dto.getRegistry())) {
            entity.setRelationship(dto.getRegistry().getRelationShip());
            entity.setOtherRelationship(dto.getRegistry().getOtherRelationship());
            entity.setFollowUpId(dto.getRegistry().getFollowUpId());
            entity.setIsMonitorSheetProvided(dto.getRegistry().getIsMonitorSheetProvided());
            entity.setMemberId(dto.getRegistry().getHouseholdMemberId());
            entity.setLatitude(dto.getRegistry().getLatitude());
            entity.setLongitude(dto.getRegistry().getLongitude());
            if (!Objects.isNull(dto.getRegistry().getNextVisitDate())) entity.setNextVisitDate(dto.getRegistry().getNextVisitDate());
            if (!Objects.isNull(dto.getRegistry().getRxBuddyDetails())) {
                entity.setName(dto.getRegistry().getRxBuddyDetails().getName());
                entity.setPhoneNumber(dto.getRegistry().getRxBuddyDetails().getPhoneNumber());
            }
        }
        return entity;
    }
}

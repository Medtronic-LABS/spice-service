package com.mdtlabs.coreplatform.spiceservice.rxbuddy.mapper;

import java.util.List;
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

        if (entity.getRelationship() != null || entity.getName() != null || entity.getPhoneNumber() != null) {
            RxBuddyDTO.RegistryDTO registry = new RxBuddyDTO.RegistryDTO();
            registry.setRelationShip(entity.getRelationship());
            registry.setIsMonitorSheetProvided(entity.getIsMonitorSheetProvided());
            registry.setHouseholdMemberId(entity.getMemberId());
            registry.setLatitude(entity.getLatitude());
            registry.setLongitude(entity.getLongitude());
            if (entity.getName() != null || entity.getPhoneNumber() != null) {
                RxBuddyDTO.RxBuddyDetailsDTO details = new RxBuddyDTO.RxBuddyDetailsDTO();
                details.setName(entity.getName());
                details.setPhoneNumber(entity.getPhoneNumber());
                registry.setRxBuddyDetails(details);
            }
            dto.setRegistry(registry);
        }

        if (entity.getFollowUps() != null && !entity.getFollowUps().isEmpty()) {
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
        dto.setRxBuddyId(followUp.getRxBuddyId());
        dto.setMonitoringSheet(followUp.getMonitoringSheet()); // Ensure it's a List<Date>
        dto.setIsSymptomsGettingWorse(followUp.getIsSymptomsGettingWorse());
        dto.setHadReactionToYourMedications(followUp.getHadReactionToYourMedications());
        dto.setLatitude(followUp.getLatitude());
        dto.setLongitude(followUp.getLongitude());
        return dto;
    }

    public RxBuddy toEntity(RxBuddyDTO dto) {
        if (dto == null) {
            return null;
        }
        RxBuddy entity = new RxBuddy();
        entity.setId(dto.getId());
        entity.setPatientMemberId(dto.getPatientMemberId());
        entity.setVillageId(dto.getVillageId());
        entity.setHouseholdId(dto.getHouseholdId());
        entity.setType(dto.getType());

        if (dto.getRegistry() != null) {
            entity.setRelationship(dto.getRegistry().getRelationShip());
            entity.setIsMonitorSheetProvided(dto.getRegistry().getIsMonitorSheetProvided());
            entity.setMemberId(dto.getRegistry().getHouseholdMemberId());
            entity.setLatitude(dto.getRegistry().getLatitude());
            entity.setLongitude(dto.getRegistry().getLongitude());
            if (dto.getRegistry().getRxBuddyDetails() != null) {
                entity.setName(dto.getRegistry().getRxBuddyDetails().getName());
                entity.setPhoneNumber(dto.getRegistry().getRxBuddyDetails().getPhoneNumber());
            }
        }
        return entity;
    }
}

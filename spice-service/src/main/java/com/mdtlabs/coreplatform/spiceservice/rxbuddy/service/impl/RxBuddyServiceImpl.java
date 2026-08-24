package com.mdtlabs.coreplatform.spiceservice.rxbuddy.service.impl;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Objects;

import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.common.dto.FollowUpDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.GeneralMedicalReviewSummaryDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ProvenanceDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ReferralDetailsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RxBuddyDTO;
import com.mdtlabs.coreplatform.spiceservice.common.enumeration.AppointmentType;
import com.mdtlabs.coreplatform.spiceservice.common.enumeration.InteractionMode;
import com.mdtlabs.coreplatform.spiceservice.common.model.CallRegister;
import com.mdtlabs.coreplatform.spiceservice.common.model.RxBuddy;
import com.mdtlabs.coreplatform.spiceservice.common.model.RxBuddyFollowUp;
import com.mdtlabs.coreplatform.spiceservice.followup.repository.CallRegisterRepository;
import com.mdtlabs.coreplatform.spiceservice.followup.service.FollowUpService;
import com.mdtlabs.coreplatform.spiceservice.rxbuddy.mapper.RxBuddyMapper;
import com.mdtlabs.coreplatform.spiceservice.rxbuddy.repository.RxBuddyFollowUpRepository;
import com.mdtlabs.coreplatform.spiceservice.rxbuddy.repository.RxBuddyRepository;
import com.mdtlabs.coreplatform.spiceservice.rxbuddy.service.RxBuddyService;
import java.util.Collections;

/**
 * Service implementation for managing RxBuddy operations.
 * <p>
 * This class provides the business logic for creating, retrieving, and updating RxBuddy records.
 * It handles the persistence of RxBuddy entities and their follow-up details, interacts with
 * {@link RxBuddyRepository}, {@link RxBuddyFollowUpRepository}, and {@link CallRegisterRepository},
 * and delegates mapping responsibilities to {@link RxBuddyMapper}.
 * </p>
 *
 * <p>
 * Additionally, this service coordinates follow-up creation through the {@link FollowUpService},
 * ensuring accurate tracking of patient interactions and follow-up records.
 * </p>
 *
 * @author John Kennedy A
 * Created on Apr 04, 2025.
 */
@Service
public class RxBuddyServiceImpl implements RxBuddyService {

    private final RxBuddyRepository rxBuddyRepository;
    private final RxBuddyMapper rxBuddyMapper;
    private final RxBuddyFollowUpRepository rxBuddyFollowUpRepository;
    private final CallRegisterRepository callRegisterRepository;
    private final FollowUpService followUpService;
    private final RxBuddyService self;

    public RxBuddyServiceImpl(RxBuddyRepository rxBuddyRepository, RxBuddyMapper rxBuddyMapper,
                              RxBuddyFollowUpRepository rxBuddyFollowUpRepository,
                              CallRegisterRepository callRegisterRepository, FollowUpService followUpService,
                              @Lazy RxBuddyService self) {
        this.rxBuddyRepository = rxBuddyRepository;
        this.rxBuddyMapper = rxBuddyMapper;
        this.rxBuddyFollowUpRepository = rxBuddyFollowUpRepository;
        this.callRegisterRepository = callRegisterRepository;
        this.followUpService = followUpService;
        this.self = self;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional
    public RxBuddyDTO createRxBuddy(RxBuddyDTO rxBuddyDTO) {
        closeRxBuddy(rxBuddyDTO.getPatientMemberId());
        RxBuddy rxBuddy = rxBuddyMapper.toEntity(rxBuddyDTO);
        rxBuddy.setCreatedBy(rxBuddyDTO.getRegistry().getProvenance().getSpiceUserId());
        rxBuddy.setUpdatedBy(rxBuddyDTO.getRegistry().getProvenance().getSpiceUserId());
        RxBuddy savedRxBuddy = rxBuddyRepository.save(rxBuddy);
        rxBuddyDTO.setId(savedRxBuddy.getId());
        if (!Objects.isNull(rxBuddyDTO.getRegistry().getNextVisitDate())) createFollowUp(rxBuddyDTO,
                rxBuddyDTO.getRegistry().getProvenance(), rxBuddyDTO.getRegistry().getNextVisitDate());
        if (!Objects.isNull(rxBuddyDTO.getFollowUps()) && !rxBuddyDTO.getFollowUps().isEmpty()) {
            self.updateRxBuddyFollowUp(rxBuddyDTO);
        }
        return rxBuddyMapper.toDto(savedRxBuddy);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<RxBuddyDTO> getRxBuddies(RequestDTO request) {

        if (request.getVillageIds() == null || request.getVillageIds().isEmpty()) {
            return Collections.emptyList();
        }
        return rxBuddyRepository.findByVillageIds(
                        request.getVillageIds(), request.getLastSyncTime(), request.getCurrentSyncTime()
                ,Objects.isNull(request.getLastSyncTime()) ? Boolean.TRUE : null)
                .stream()
                .map(rxBuddyMapper::toDto)
                .toList();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional
    public RxBuddyDTO updateRxBuddyFollowUp(RxBuddyDTO rxBuddyDTO) {
        if (Objects.nonNull(rxBuddyDTO.getFollowUps()) && !rxBuddyDTO.getFollowUps().isEmpty()) {
            List<RxBuddyFollowUp> rxBuddyFollowUps = new ArrayList<>();
            for (RxBuddyDTO.FollowUpDTO followUpDTO : rxBuddyDTO.getFollowUps()) {
                if (Objects.nonNull(followUpDTO)) {
                    RxBuddyFollowUp rxBuddyFollowUp = mapRxBuddyFollowUp(followUpDTO, rxBuddyDTO.getId());
                    rxBuddyFollowUp.setCreatedBy(followUpDTO.getProvenance().getSpiceUserId());
                    rxBuddyFollowUp.setUpdatedBy(followUpDTO.getProvenance().getSpiceUserId());
                    rxBuddyFollowUps.add(rxBuddyFollowUp);
                }
            }
            rxBuddyFollowUpRepository.saveAll(rxBuddyFollowUps);
            for (RxBuddyDTO.FollowUpDTO followUpDTO : rxBuddyDTO.getFollowUps()) {
                if (Objects.nonNull(followUpDTO)) {
                    createFollowUp(rxBuddyDTO, followUpDTO.getProvenance(), followUpDTO.getNextVisitDate());
                }
            }
        }
        return rxBuddyDTO;
    }

    private RxBuddyFollowUp mapRxBuddyFollowUp(RxBuddyDTO.FollowUpDTO followUpDTO, Long rxBuddyId) {
        RxBuddyFollowUp entity = new RxBuddyFollowUp();
        entity.setRxBuddyId(rxBuddyId);
        entity.setMonitoringSheet(followUpDTO.getMonitoringSheet());
        entity.setIsSymptomsGettingWorse(followUpDTO.getIsSymptomsGettingWorse());
        entity.setHadReactionToYourMedications(followUpDTO.getHadReactionToYourMedications());
        entity.setLatitude(followUpDTO.getLatitude());
        entity.setLongitude(followUpDTO.getLongitude());
        entity.setFollowUpId(followUpDTO.getFollowUpId());
        entity.setNextVisitDate(followUpDTO.getNextVisitDate());
        return entity;
    }

    /**
     * Creates a new call register follow-up for a patient handled by RxBuddy.
     * <p>
     * This method first checks for any existing incomplete call register entries for the given member.
     * If found, it marks them as completed and updates the interaction mode to "ASSESSMENT".
     * Then, it creates a new follow-up entry for the patient with the provided next visit date.
     * </p>
     *
     * @param rxBuddyDTO   the DTO containing RxBuddy patient and household details
     * @param provenance   the provenance object with metadata like modified date and user ID
     * @param nextVisitDate the date for the next scheduled visit
     */
    private void createFollowUp(RxBuddyDTO rxBuddyDTO, ProvenanceDTO provenance, Date nextVisitDate) {
        // check and close previous follow up for the patient, rx buddy taking care of.
        if(Objects.nonNull(nextVisitDate)) {
            List<CallRegister> callRegisters = callRegisterRepository.findByMemberIdAndEncounterTypeInAndTypeInAndIsCompletedAndIsDeletedFalse(rxBuddyDTO.getPatientMemberId(),
                    List.of(Constants.RX_BUDDY), List.of(AppointmentType.HH_VISIT), Boolean.FALSE);
            callRegisters.forEach(callRegister -> {
                callRegister.setIsCompleted(Boolean.TRUE);
                callRegister.setLastInteractionMode(InteractionMode.ASSESSMENT);
                callRegister.setUpdatedBy(provenance.getSpiceUserId());
            });
            callRegisterRepository.saveAll(callRegisters);

            // creates new follow up for the patient, rx buddy taking care of.
            FollowUpDTO followUpDTO = getFollowUpDTO(rxBuddyDTO, provenance, nextVisitDate);
            followUpService.createFollowUp(followUpDTO);
        }
    }

    /**
     * Builds and returns a FollowUpDTO populated with RxBuddy and provenance information.
     *
     * @param rxBuddyDTO    the DTO containing patient, household, and village IDs
     * @param provenance    the provenance object with metadata like modified date and user ID
     * @param nextVisitDate the scheduled date for the next visit
     * @return a fully populated FollowUpDTO instance
     */
    private static FollowUpDTO getFollowUpDTO(RxBuddyDTO rxBuddyDTO, ProvenanceDTO provenance, Date nextVisitDate) {
        FollowUpDTO followUpDTO = new FollowUpDTO();
        followUpDTO.setAppType(Constants.COMMUNITY);
        followUpDTO.setPatientId(rxBuddyDTO.getPatientId());
        followUpDTO.setEncounterType(Constants.RX_BUDDY);
        followUpDTO.setEncounterName(Constants.RX_BUDDY);
        followUpDTO.setPatientStatus(Constants.ON_TREATMENT);
        followUpDTO.setNextVisitDate(nextVisitDate);
        followUpDTO.setHouseholdId(rxBuddyDTO.getHouseholdId());
        followUpDTO.setMemberId(rxBuddyDTO.getPatientMemberId());
        followUpDTO.setEncounterDate(provenance.getModifiedDate());
        followUpDTO.setType(AppointmentType.HH_VISIT);
        followUpDTO.setReason(Constants.TB_SYMPTOMS);
        followUpDTO.setVillageId(rxBuddyDTO.getVillageId());
        followUpDTO.setProvenance(provenance);
        return followUpDTO;
    }

    /**
     * Closes the active RxBuddy record for a given member by marking it as inactive and deleted.
     * <p>
     * This method looks up an RxBuddy entity by the provided member ID, and if an active, non-deleted
     * record is found, it sets the record as inactive and deleted, then saves the updated entity.
     * </p>
     *
     * @param memberId the ID of the member whose RxBuddy record should be closed
     */
    public void closeRxBuddy(String memberId) {
        RxBuddy rxBuddy = rxBuddyRepository.findByPatientMemberIdAndIsDeletedFalseAndIsActiveTrue(memberId);
        if (Objects.nonNull(rxBuddy)) {
            rxBuddy.setActive(false);
            rxBuddy.setDeleted(true);
            rxBuddyRepository.save(rxBuddy);
        }
    }

    /**
     * Creates a follow-up using details from a referral.
     *
     * @param referralDetailsDTO the DTO containing referral details for the patient
     */
    public void createFollowUp(ReferralDetailsDTO referralDetailsDTO) {
        FollowUpDTO followUpDTO = constructFollowUpDetails(referralDetailsDTO.getPatientId()
                , referralDetailsDTO.getHouseholdId(), referralDetailsDTO.getMemberId()
                , referralDetailsDTO.getProvenance(), referralDetailsDTO.getVillageId());
        followUpService.createFollowUp(followUpDTO);
    }

    /**
     * Creates a follow-up using details from a general medical review summary.
     *
     * @param generalMedicalReviewSummaryDTO the DTO containing general medical review summary details
     */
    public void createFollowUp(GeneralMedicalReviewSummaryDTO generalMedicalReviewSummaryDTO) {
        FollowUpDTO followUpDTO = constructFollowUpDetails(generalMedicalReviewSummaryDTO.getPatientId()
                , generalMedicalReviewSummaryDTO.getHouseholdId(), generalMedicalReviewSummaryDTO.getMemberId()
                , generalMedicalReviewSummaryDTO.getProvenance(), generalMedicalReviewSummaryDTO.getVillageId());
        followUpService.createFollowUp(followUpDTO);
    }

    /**
     * Constructs a FollowUpDTO object with the provided patient and visit details.
     *
     * @param patientId    the ID of the patient
     * @param householdId  the ID of the patient's household
     * @param memberId     the ID of the household member
     * @param provenanceDTO the provenance data containing user data
     * @param villageId    the ID of the village
     * @return the constructed FollowUpDTO with all required details populated
     */
    private FollowUpDTO constructFollowUpDetails(String patientId, String householdId
            , String memberId, ProvenanceDTO provenanceDTO, String villageId) {
        FollowUpDTO followUpDTO = new FollowUpDTO();
        followUpDTO.setAppType(Constants.COMMUNITY);
        followUpDTO.setPatientId(patientId);
        followUpDTO.setEncounterType(Constants.RX_BUDDY);
        followUpDTO.setEncounterName(Constants.RX_BUDDY);
        followUpDTO.setPatientStatus(Constants.ON_TREATMENT);
        followUpDTO.setNextVisitDate(new Date(provenanceDTO.getModifiedDate().getTime() + (2 * 86_400_000)));
        followUpDTO.setHouseholdId(householdId);
        followUpDTO.setMemberId(memberId);
        followUpDTO.setEncounterDate(provenanceDTO.getModifiedDate());
        followUpDTO.setType(AppointmentType.HH_VISIT);
        followUpDTO.setReason(Constants.TB_SYMPTOMS);
        followUpDTO.setVillageId(villageId);
        followUpDTO.setProvenance(provenanceDTO);
        return followUpDTO;
    }
}


package com.mdtlabs.coreplatform.spiceservice.immunisation.service.impl;

import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.modelmapper.ModelMapper;
import org.modelmapper.TypeToken;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.util.DateUtil;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ImmunisationDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ImmunisationRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ImmunisationSummaryDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.spiceservice.immunisation.repository.ImmunisationRepository;
import com.mdtlabs.coreplatform.spiceservice.immunisation.service.ImmunisationService;
import com.mdtlabs.coreplatform.spiceservice.followup.service.FollowUpService;
import com.mdtlabs.coreplatform.spiceservice.followup.repository.CallRegisterRepository;
import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.common.dto.FollowUpDTO;
import com.mdtlabs.coreplatform.spiceservice.common.enumeration.AppointmentType;
import com.mdtlabs.coreplatform.spiceservice.common.enumeration.InteractionMode;
import com.mdtlabs.coreplatform.spiceservice.common.model.CallRegister;

/**
 * <p>
 * This class is a service class to perform operation on Immunisation operations.
 * </p>
 *
 * @author Premkalyan Sekar created on Feb 14, 2025
 */
@Service
public class ImmunisationServiceImpl implements ImmunisationService {

    private final FhirServiceApiInterface fhirServiceApiInterface;

    private final ImmunisationRepository immunisationRepository;

    private final ModelMapper modelMapper;

    private final FollowUpService followUpService;

    private final CallRegisterRepository callRegisterRepository;

    public ImmunisationServiceImpl(FhirServiceApiInterface fhirServiceApiInterface,
                                   ImmunisationRepository immunisationRepository, ModelMapper modelMapper,
                                   FollowUpService followUpService, CallRegisterRepository callRegisterRepository) {
        this.fhirServiceApiInterface = fhirServiceApiInterface;
        this.immunisationRepository = immunisationRepository;
        this.modelMapper = modelMapper;
        this.followUpService = followUpService;
        this.callRegisterRepository = callRegisterRepository;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Map<String, String> createOrUpdateImmunisation(ImmunisationRequestDTO requestDTO) {
        return fhirServiceApiInterface.createOrUpdateImmunisation(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), CommonUtil.getTenantId(), requestDTO);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<ImmunisationDTO> getImmunisation(RequestDTO requestDTO) {
        List<ImmunisationDTO> immunisationData =  fhirServiceApiInterface.getImmunisation(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), CommonUtil.getTenantId(), requestDTO);

        List<ImmunisationDTO> immunisationMetas =
                modelMapper.map(immunisationRepository.findAllByIsActiveTrueAndIsDeletedFalse(),
                        new TypeToken<List<ImmunisationDTO>>() {}.getType());
        return mapImmunisationWithMeta(immunisationData, immunisationMetas, requestDTO.getBirthDate());
    }

    /**
     * <p>
     *     Method used to map the immunisation data with me meta details.
     * </p>
     *
     * @param immunisationData  - Immunisation data against the Patient id
     * @param immunisationMetas - Immunisation static meta details
     * @param birthDate         - Date of Birth of Patient
     * @return                  - Returns the list of immunisation details.
     */
    private List<ImmunisationDTO> mapImmunisationWithMeta(List<ImmunisationDTO> immunisationData,
                                                        List<ImmunisationDTO> immunisationMetas, Date birthDate) {
        for (ImmunisationDTO meta : immunisationMetas) {
            ImmunisationDTO matchedDTO = immunisationData.stream().filter(dto ->
                    matchesCriteria(dto, meta)).findFirst().orElse(null);

            if (Objects.nonNull(matchedDTO)) {
                meta.setId(matchedDTO.getId());
                meta.setStatus(matchedDTO.getStatus());
                meta.setVaccinatedDate(matchedDTO.getVaccinatedDate());
                meta.setScheduledDate(matchedDTO.getScheduledDate());
                meta.setReason(matchedDTO.getReason());
            } else {
                meta.setId(null);
                meta.setScheduledDate(DateUtil.getVaccineScheduledDate(meta.getType(),
                        meta.getValue(), birthDate));
            }
        }
        return immunisationMetas;
    }

    /**
     * <p>
     *     Matched criteria for immunisation check.
     * </p>
     *
     * @param dto  - Immunisation DTO.
     * @param meta - Immunisation Meta details
     * @return     - Returns boolean value for matched criteria.
     */
    private boolean matchesCriteria(ImmunisationDTO dto, ImmunisationDTO meta) {
        return dto.getVaccineName().equals(meta.getVaccineName())
                && dto.getType().equals(meta.getType())
                && dto.getValue().equals(meta.getValue());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public ImmunisationSummaryDTO getImmunisationSummary(RequestDTO requestDTO) {
        return fhirServiceApiInterface.getImmunisationSummary(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), CommonUtil.getTenantId(), requestDTO);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Map<String, String> createImmunisationSummary(ImmunisationSummaryDTO request) {
        Map<String, String> resposeMap =  fhirServiceApiInterface.createImmunisationSummary(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), CommonUtil.getTenantId(), request);
        if (Objects.nonNull(resposeMap)) {
            createImmunisationFollowUp(request);
        }
        return resposeMap;
    }

    /**
     * <p>
     *     Methos used to create the Followup for the immunisation summary
     * </p>
     *
     * @param summaryDTO - Immunisation summary dto
     */
    private void createImmunisationFollowUp(ImmunisationSummaryDTO summaryDTO) {
        boolean hasNextVaccinationDate = Objects.nonNull(summaryDTO.getNextVaccinationDate());
        closeFollowUps(summaryDTO.getMemberId(), List.of(Constants.IMMUNISATION), List.of(AppointmentType.MEDICAL_REVIEW));

        if (hasNextVaccinationDate) {
            createFollowUp(summaryDTO);
        }
    }

    /**
     * <p>
     *     Create followup for the immunisation
     * </p>
     *
     * @param summaryDTO - Immunisation summary object
     */
    private void createFollowUp(ImmunisationSummaryDTO summaryDTO) {
        FollowUpDTO followUpDTO = constructImmunisationFollowUpDetails(summaryDTO);
        followUpService.createFollowUp(followUpDTO);
    }

    /**
     * <p>
     *     Method used to construct the FollowUP dto from Immunisation summary
     * </p>
     *
     * @param summaryDTO - Immunisation summary dto
     * @return           - Returns the followup data transfer object
     */
    private FollowUpDTO constructImmunisationFollowUpDetails(ImmunisationSummaryDTO summaryDTO) {
        FollowUpDTO followUpDTO = new FollowUpDTO();
        followUpDTO.setPatientId(summaryDTO.getPatientId());
        followUpDTO.setEncounterType(Constants.IMMUNISATION);
        followUpDTO.setEncounterName(Constants.IMMUNISATION);
        followUpDTO.setNextVisitDate(summaryDTO.getNextVaccinationDate());
        followUpDTO.setEncounterDate(summaryDTO.getProvenance().getModifiedDate());
        followUpDTO.setMemberId(summaryDTO.getMemberId());
        followUpDTO.setType(AppointmentType.MEDICAL_REVIEW);
        followUpDTO.setEncounterId(summaryDTO.getEncounterId());
        followUpDTO.setVillageId(summaryDTO.getVillageId());
        followUpDTO.setFirstInteractionMode(InteractionMode.MEDICAL_REVIEW);
        followUpDTO.setProvenance(summaryDTO.getProvenance());
        followUpDTO.setPatientStatus(Constants.IMMUNISATION);
        return followUpDTO;
    }

    /**
     * <p>
     *     Close followups for the immunisation
     * </p>
     *
     * @param memberId            - member Id
     * @param referralTicketTypes - referral ticket types
     * @param appointmentTypes    - appointment types
     */
    private void closeFollowUps(String memberId, List<String> referralTicketTypes, List<AppointmentType> appointmentTypes) {
        List<CallRegister> callRegisters = callRegisterRepository.findByMemberIdAndEncounterTypeInAndTypeInAndIsCompletedAndIsDeletedFalse(
                memberId, referralTicketTypes, appointmentTypes, Boolean.FALSE);
        callRegisters.forEach(callRegister -> {
            callRegister.setIsCompleted(Boolean.TRUE);
            callRegister.setLastInteractionMode(InteractionMode.MEDICAL_REVIEW);
        });
        callRegisterRepository.saveAll(callRegisters);
    }
}

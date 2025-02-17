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

    public ImmunisationServiceImpl(FhirServiceApiInterface fhirServiceApiInterface,
                                   ImmunisationRepository immunisationRepository, ModelMapper modelMapper) {
        this.fhirServiceApiInterface = fhirServiceApiInterface;
        this.immunisationRepository = immunisationRepository;
        this.modelMapper = modelMapper;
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
                    dto.getVaccineName().equals(meta.getVaccineName())).findFirst().orElse(null);

            if (Objects.nonNull(matchedDTO)) {
                meta.setId(matchedDTO.getId());
                meta.setStatus(matchedDTO.getStatus());
                meta.setVaccinatedDate(matchedDTO.getVaccinatedDate());
                meta.setScheduledDate(matchedDTO.getScheduledDate());
            } else {
                meta.setId(null);
                meta.setScheduledDate(DateUtil.getVaccineScheduledDate(meta.getType(),
                        meta.getValue(), birthDate));
            }
        }
        return immunisationMetas;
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
        return fhirServiceApiInterface.createImmunisationSummary(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), CommonUtil.getTenantId(), request);
    }
}

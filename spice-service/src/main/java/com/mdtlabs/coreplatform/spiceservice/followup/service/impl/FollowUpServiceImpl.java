package com.mdtlabs.coreplatform.spiceservice.followup.service.impl;

import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotAcceptableException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.common.model.CallRegisterDetails;
import com.mdtlabs.coreplatform.spiceservice.followup.repository.CallRegisterDetailsRepository;
import com.mdtlabs.coreplatform.spiceservice.followup.repository.CallRegisterRepository;
import com.mdtlabs.coreplatform.spiceservice.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.model.CallRegister;
import com.mdtlabs.coreplatform.spiceservice.common.dto.FollowUpDTO;
import com.mdtlabs.coreplatform.spiceservice.followup.service.FollowUpService;
import org.modelmapper.Conditions;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

/**
 * <p>
 * This class is a service class to perform operation on follow up
 * operations.
 * </p>
 *
 * @author Maria Antony Created on April 29, 2024.
 */
@Service
public class FollowUpServiceImpl implements FollowUpService {

    @Autowired
    private CallRegisterRepository callRegisterRepository;

    @Autowired
    private CallRegisterDetailsRepository callRegisterDetailsRepository;

    @Value("${app.followup-call-attempts}")
    private long callAttempts;

    /**
     * {@inheritDoc}
     */
    public FollowUpDTO createFollowUp(FollowUpDTO followUp) {
        ModelMapper mapper = new ModelMapper();
        CallRegister callRegister = mapper.map(followUp, CallRegister.class);
        callRegister.setRetryAttempts(callAttempts);
        callRegister.setIsCompleted(Boolean.FALSE);
        callRegister = callRegisterRepository.save(callRegister);
        return mapper.map(callRegister, FollowUpDTO.class);
    }

    /**
     * {@inheritDoc}
     */
    public FollowUpDTO updateFollowUp(FollowUpDTO followUp) {
        if (Objects.isNull(followUp.getId())) {
            throw new DataNotAcceptableException(1010);
        }
        CallRegister callRegister = callRegisterRepository.findByIdAndIsDeletedFalse(followUp.getId());
        if (Objects.isNull(callRegister)) {
            throw new DataNotFoundException(1011);
        }
        ModelMapper mapper = new ModelMapper();
        mapper.getConfiguration().setPropertyCondition(Conditions.isNotNull());
        mapper.map(followUp, callRegister);
        callRegister.setIsCompleted(callRegister.getRetryAttempts() == Constants.ZERO);
        callRegister = callRegisterRepository.save(callRegister);
        if (Objects.nonNull(followUp.getFollowUpDetailsList())) {
            CallRegister finalCallRegister = callRegister;
            followUp.getFollowUpDetailsList().forEach(followUpDetails -> {
                CallRegisterDetails callRegisterDetails = mapper.map(followUpDetails, CallRegisterDetails.class);
                callRegisterDetails.setCallRegister(finalCallRegister);
                callRegisterDetailsRepository.save(callRegisterDetails);
            });
        }
        return mapper.map(callRegister, FollowUpDTO.class);
    }

    /**
     * {@inheritDoc}
     */
    public List<FollowUpDTO> getFollowUpList(RequestDTO request) {
        ModelMapper mapper = new ModelMapper();
        return callRegisterRepository.findByVillageIdInAndIsCompletedAndIsDeletedFalse(request.getVillageIds(),
                Boolean.FALSE).stream().map(callRegister -> mapper.map(callRegister, FollowUpDTO.class)).toList();
    }

}

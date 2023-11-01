package com.mdtlabs.coreplatform.spiceservice.metadata.service.impl;

import java.util.List;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.common.Constants;
import com.mdtlabs.coreplatform.common.model.entity.spice.ModelQuestions;
import com.mdtlabs.coreplatform.common.service.impl.GenericServiceImpl;
import com.mdtlabs.coreplatform.spiceservice.metadata.repository.ModelQuestionsRepository;
import com.mdtlabs.coreplatform.spiceservice.metadata.service.ModelQuestionsService;

/**
 * <p>
 * This service class contain all the business logic for ModelQuestions module and perform
 * all the user operation here.
 * </p>
 *
 * @author VigneshKumar created on Jun 30, 2022
 */
@Service
public class ModelQuestionsServiceImpl extends GenericServiceImpl<ModelQuestions> implements ModelQuestionsService {

    @Autowired
    private ModelQuestionsRepository modelQuestionsRepository;
    
    /**
     * {@inheritDoc}
     */
    public List<ModelQuestions> getModelQuestions() {
        if(Constants.MODEL_QUESTIONS.isEmpty()) {
            Constants.MODEL_QUESTIONS = modelQuestionsRepository.findByIsDeletedFalseAndIsActiveTrue();
        }
        return Constants.MODEL_QUESTIONS;
    }
    
    /**
     * {@inheritDoc}
     */
    public List<ModelQuestions> getModelQuestionsByIsDefault() {
        return modelQuestionsRepository.findByIsDefaultAndIsDeleted(Boolean.TRUE, Boolean.FALSE);
    }
    
    /**
     * {@inheritDoc}
     */
    public List<ModelQuestions> getModelQuestionsByWorkflow(Long countryId, Set<String> workflows) {
        return modelQuestionsRepository.getModelQuestionByWorkflow(countryId, workflows);
    }

}

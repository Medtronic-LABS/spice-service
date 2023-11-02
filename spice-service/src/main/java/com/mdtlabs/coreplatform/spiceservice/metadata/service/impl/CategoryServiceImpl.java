package com.mdtlabs.coreplatform.spiceservice.metadata.service.impl;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.common.model.entity.spice.Category;
import com.mdtlabs.coreplatform.spiceservice.metadata.repository.CategoryRepository;
import com.mdtlabs.coreplatform.spiceservice.metadata.service.CategoryService;

/**
 * <p>
 * This service class contain all the business logic for category module for medication.
 * </p>
 *
 * @author Arunkumar created on Oct 06, 2023
 */
@Service
public class CategoryServiceImpl implements CategoryService {
    
    @Autowired
    private CategoryRepository categoryRepository;

    /**
     * {@inheritDoc}
     */
    public List<Category> getCategories() {
        return categoryRepository.findByIsDeletedFalseAndIsActiveTrueOrderByDisplayOrder();
    }
    
}

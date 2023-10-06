package com.mdtlabs.coreplatform.spiceservice.metadata.service;

import java.util.List;

import com.mdtlabs.coreplatform.common.model.entity.spice.Category;
import com.mdtlabs.coreplatform.common.model.entity.spice.ClassificationBrand;
import com.mdtlabs.coreplatform.common.service.GenericTenantService;

/**
 * <p>
 * This an interface class for category module you can implemented this class in any
 * class.
 * </p>
 *
 * @author Arunkumar created on Oct 06, 2023
 */
public interface CategoryService {
    
    /**
     * Retrieves category list for medication create/edit.
     *
     */    
    public List<Category> getCategories();

}

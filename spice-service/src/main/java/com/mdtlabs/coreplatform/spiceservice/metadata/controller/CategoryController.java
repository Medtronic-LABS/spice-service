package com.mdtlabs.coreplatform.spiceservice.metadata.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mdtlabs.coreplatform.common.model.entity.spice.Category;
import com.mdtlabs.coreplatform.spiceservice.metadata.service.CategoryService;

/**
 * <p>
 * A controller used to perform api operations related to Category module
 * </p>
 *
 * @author ArunKumar created on Oct 06, 2023
 */
@RestController
@RequestMapping(value = "/category")
public class CategoryController {
    
    @Autowired
    private CategoryService categoryService;
    
    /**
     * Method to get category list for medication
     * @return - List of categories
     */
    @GetMapping("/list")
    public List<Category> getCategories() {
        return categoryService.getCategories();
    }
}

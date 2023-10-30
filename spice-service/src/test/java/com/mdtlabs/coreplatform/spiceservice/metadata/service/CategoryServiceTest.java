package com.mdtlabs.coreplatform.spiceservice.metadata.service;

import com.mdtlabs.coreplatform.common.model.entity.spice.Category;
import com.mdtlabs.coreplatform.spiceservice.metadata.repository.CategoryRepository;
import com.mdtlabs.coreplatform.spiceservice.metadata.service.impl.CategoryServiceImpl;
import com.mdtlabs.coreplatform.spiceservice.util.TestDataProvider;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.mockito.Mockito.when;

/**
 * <p>
 * </p>
 *
 * @author Arunkumar
 */
@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {

    @InjectMocks
    private CategoryServiceImpl categoryService;

    @Mock
    private CategoryRepository categoryRepository;

    @Test
    void getCategories() {
        //given
        List<Category> categoryList = List.of(TestDataProvider.getCategory());

        //when
        when(categoryRepository.findByIsDeletedFalseAndIsActiveTrueOrderByDisplayOrder()).thenReturn(categoryList);

        //then
        List<Category> categories = categoryService.getCategories();
        Assertions.assertEquals(categoryList.size(), categories.size());
    }
}
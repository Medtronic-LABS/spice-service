package com.mdtlabs.coreplatform.spiceservice.staticdata.service.impl;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.spiceservice.common.model.FormMetaUi;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.FormMetaUiRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.service.FormMetaService;
import com.mdtlabs.coreplatform.spiceservice.common.CommonUtil;
import com.mdtlabs.coreplatform.spiceservice.common.ConfigVersionService;


/**
 * <p>
 * This service class contain all the business logic for FormMetaService module and perform
 * all the user operation here.
 * </p>
 *
 * @author Tamilarasi Shanmugasundaram created on Aug 8, 2022
 */
@Service
public class FormMetaServiceImpl implements FormMetaService {

    private final FormMetaUiRepository formMetaUiRepository;

    private final ConfigVersionService configVersionService;

    /** UHIS-3200: used only while config.version.enabled is on; reloads when config:version moves. */
    private final ConfigVersionService.Cache<List<FormMetaUi>> formMetaUis = new ConfigVersionService.Cache<>();

    @Autowired
    public FormMetaServiceImpl(FormMetaUiRepository formMetaUiRepository, ConfigVersionService configVersionService) {
        this.formMetaUiRepository = formMetaUiRepository;
        this.configVersionService = configVersionService;
    }

    /**
     * {@inheritDoc}
     */
    public List<FormMetaUi> getMetaForms() {
        if (configVersionService.isEnabled()) {
            return formMetaUis.get(configVersionService, formMetaUiRepository::findByIsDeletedFalseAndIsActiveTrue);
        }
        if (CommonUtil.getCommonListsInstance().getFormMetaUis().isEmpty()) {
            CommonUtil.getCommonListsInstance().setFormMetaUis(formMetaUiRepository.findByIsDeletedFalseAndIsActiveTrue());
        }
        return CommonUtil.getCommonListsInstance().getFormMetaUis();
    }

    /**
     * {@inheritDoc}
     */
    public FormMetaUi getMetaForms(String formName) {
        return getMetaForms().stream().filter(obj -> formName.equals(obj.getFormName())).findFirst().orElse(null);
    }
}

package com.mdtlabs.coreplatform.spiceservice.common;

import java.util.ArrayList;
import java.util.List;

import com.mdtlabs.coreplatform.spiceservice.common.model.FormMetaUi;

/**
 * <p>
 * To define the common list values used all over the application.
 * </p>
 *
 * @author Tamilarasi Shanmugasundaram created on Aug 08, 2024
 */
public class CommonLists {
    private List<FormMetaUi> formMetaUis = new ArrayList<>();

    public List<FormMetaUi> getFormMetaUis() {
        return formMetaUis;
    }
    public void setFormMetaUis(List<FormMetaUi> formMetaUis) {
        this.formMetaUis = formMetaUis;
    }
}

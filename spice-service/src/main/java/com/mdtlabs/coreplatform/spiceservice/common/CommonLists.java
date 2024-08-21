package com.mdtlabs.coreplatform.spiceservice.common;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.mdtlabs.coreplatform.spiceservice.common.model.FormMetaUi;
import com.mdtlabs.coreplatform.spiceservice.common.model.Message;

/**
 * <p>
 * To define the common list values used all over the application.
 * </p>
 *
 * @author Tamilarasi Shanmugasundaram created on Aug 08, 2024
 */
public class CommonLists {
    private List<FormMetaUi> formMetaUis = new ArrayList<>();
    private List<Message> messages = new ArrayList<>();
    private Map<Long, Map<String, Map<Long, String>>> cultureValuesMap = new HashMap<>();
    private Map<Long, Map<String, Map<Long, Object>>> jsonCultureValuesMap = new HashMap<>();

    public List<FormMetaUi> getFormMetaUis() {
        return formMetaUis;
    }
    public void setFormMetaUis(List<FormMetaUi> formMetaUis) {
        this.formMetaUis = formMetaUis;
    }

    public List<Message> getMessages() {
        return messages;
    }
    public void setMessages(List<Message> messages) {
        this.messages = messages;
    }
    public Map<Long, Map<String, Map<Long, String>>> getCultureValuesMap() {
        return cultureValuesMap;
    }
    public void setCultureValuesMap(Map<Long, Map<String, Map<Long, String>>> cultureValuesMap) {
        this.cultureValuesMap = cultureValuesMap;
    }

    public Map<Long, Map<String, Map<Long, Object>>> getJsonCultureValuesMap() {
        return jsonCultureValuesMap;
    }

    public void setJsonCultureValuesMap(Map<Long, Map<String, Map<Long, Object>>> jsonCultureValuesMap) {
        this.jsonCultureValuesMap = jsonCultureValuesMap;
    }
}

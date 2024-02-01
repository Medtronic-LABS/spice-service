package com.mdtlabs.coreplatform.adminservice.message;

/**
 * <p>
 *   Success code to fetch message from property. Property
 *   file(application.property) present in resource folder.
 * </p>
 *
 * @author Vigneshkumar created on Jun 30, 2022
 *
 */
public enum SuccessCode {

    //File
    FILE_UPLOAD(1001),
    FILE_DOWNLOAD(1002),


    WORKFLOW_SAVE(2101),
    WORKFLOW_UPDATE(2102),
    GET_WORKFLOW(2103),
    WORKFLOW_DELETE(2104),

    REGION_CUSTOMIZATION_SAVE(2151),
    REGION_CUSTOMIZATION_UPDATE(2152),
    GET_REGION_CUSTOMIZATION(2153),

    // REGION_DELETE(2154),

    USER_SAVE(15001),
    USER_UPDATE(15002),
    GET_USERS(15003),
    GET_USER(15004),
    USER_DELETE(15005),

    //Medication
    MEDICATION_SAVE(12001),
    MEDICATION_UPDATE(12002),
    GET_MEDICATION(12003),
    GET_MEDICATIONS(12004),
    MEDICATION_STATUS_UPDATE(12005),

    //Lab test
    LABTEST_SAVE(18001),
    LABTEST_UPDATE(18002),
    GET_LABTEST(18003),
    GET_LABTESTS(18004),
    LABTEST_DELETE(18005),
    COUNTRY_UPDATE(19002),
    GET_COUNTRY(19003),
    HEALTH_FACILITY_UPDATE(27002),
    GET_HEALTH_FACILITY(27008),
    HEALTH_FACILITY_ADMIN_SAVE(27005),
    HEALTH_FACILITY_ADMIN_UPDATE(27006),
    HEALTH_FACILITY_ADMIN_REMOVE(27007),

	REGION_ADMIN_SAVE(19011),
	REGION_ADMIN_UPDATE(19012),
	REGION_ADMIN_DELETE(19013),
    
    GET_VILLAGE_LIST(1300),
    GET_CHIEFDOM_LIST(1301),
    GET_DISTRICT_LIST(1302);

	private int key;

	SuccessCode(int key) {
		this.key = key;
	}

	public int getKey() {
		return this.key;
	}
}

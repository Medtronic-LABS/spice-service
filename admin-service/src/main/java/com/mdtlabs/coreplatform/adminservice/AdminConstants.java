package com.mdtlabs.coreplatform.adminservice;

import lombok.NoArgsConstructor;

/**
 * <p>
 * The AdminConstants class contains constants for various field names used in a admin service.
 * </p>
 *
 * @author Divya S
 */
@NoArgsConstructor
public class AdminConstants {

    public static final String COUNTRY = "country";
    public static final String DIVISION = "division";
    public static final String DISTRICT = "district";
    public static final String COUNTY = "county";
    public static final String SUB_COUNTY = "sub county";
    public static final String CHIEFDOM = "chiefdom";
    public static final String HEALTH_FACILITY = "healthfacility";
    public static final String VILLAGE = "village";

    public static final String COUNTRY_CODE = "country code";
    public static final String DIVISION_CODE = "division code";
    public static final String CHIEFDOM_CODE = "chiefdom code";
    public static final String DISTRICT_CODE = "district code";
    public static final String COUNTY_CODE = "county code";
    public static final String SUB_COUNTY_CODE = "sub county code";
    public static final String HEALTH_FACILITY_CODE = "hf_code";
    public static final String VILLAGE_CODE = "village code";
    public static final String VILLAGE_TYPE = "village type";
    public static final String SUB_VILLAGE = "sub village";
    public static final String SUB_VILLAGE_CODE = "sub village code";


    public static final String COUNTRIES = "countries";
    public static final String DISTRICTS = "districts";
    public static final String CHIEFDOMS = "chiefdoms";
    public static final String HEALTH_FACILITIES = "healthfacilities";
    public static final String VILLAGES = "villages";

    public static final String VILLAGE_REFERENCE = "__village__";
    public static final String ID_REFERENCE = "__id__";
    public static final String WORKSHEET = "Worksheet";

    public static final String KEY_COUNTRY_CODE = "countryCode";
    public static final String KEY_DISTRICT_CODE = "districtCode";
    public static final String KEY_CHIEFDOM_CODE = "chiefdomCode";
    public static final String KEY_VILLAGE_CODE = "villageCode";

    public static final String KEY_COUNTRY_ID = "countryId";
    public static final String KEY_DIVISION_ID = "divisionId";
    public static final String KEY_DISTRICT_ID = "districtId";
    public static final String KEY_CHIEFDOM_ID = "chiefdomId";
    public static final String KEY_VILLAGE_ID = "villageId";

    public static final String KEY_COUNTRY_NAME = "countryName";
    public static final String KEY_DIVISION_NAME = "divisionName";
    public static final String KEY_DIVISION_CODE = "divisionCode";
    public static final String KEY_DISTRICT_NAME = "districtName";
    public static final String KEY_CHIEFDOM_NAME = "chiefdomName";
    public static final String KEY_VILLAGE_NAME = "villageName";
    public static final String KEY_VILLAGE_TYPE = "villageType";
    public static final String KEY_SUB_VILLAGE_NAME = "subVillageName";
    public static final String KEY_SUB_VILLAGE_CODE = "subVillageCode";
    public static final String KEY_COUNTRY_TENANT_ID = "countryTenantId";
    public static final String KEY_DIVISION_TENANT_ID = "divisionTenantId";
    public static final String KEY_DISTRICT_TENANT_ID = "districtTenantId";
    public static final String KEY_CHIEFDOM_TENANT_ID = "chiefdomTenantId";
    public static final String KEY_PARENT_TENANT_ID = "parentTenantId";
    public static final String VILLAGE_LOG = "In Data Controller, getting villages list";

    /** Error message when uploaded file has unsupported or legacy hierarchy structure. */
    public static final String INVALID_HIERARCHY_MESSAGE = "Please upload excel with column names as per template.";

    /** Message when countryId is invalid (e.g. ≤ 0). */
    public static final String INVALID_COUNTRY_ID_MESSAGE = "Invalid countryId";
    /** Message when uploaded file is empty or null. */
    public static final String MSG_FILE_EMPTY_OR_NULL = "File is empty or null";
    /** Message when Excel file has no sheets. */
    public static final String MSG_EXCEL_NO_SHEETS = "Excel file has no sheets";
    /** Message when first sheet is null. */
    public static final String MSG_FIRST_SHEET_NULL = "First sheet is null";
    /** Message when header row is null or missing. */
    public static final String MSG_HEADER_ROW_NULL = "Header row is null or missing in Excel file";
    /** Message when a required column from display values is missing in the upload file (append label). */
    public static final String MSG_REQUIRED_COLUMN_NOT_FOUND = "Required column from display values not found in file: ";

    /** Content type for .xlsx workbooks. */
    public static final String CONTENT_TYPE_XLSX = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
    /** Content type for legacy Excel. */
    public static final String CONTENT_TYPE_XLS = "application/vnd.ms-excel";
    /** File extension for Excel workbook. */
    public static final String FILE_EXT_XLSX = ".xlsx";
    /** File extension for legacy Excel. */
    public static final String FILE_EXT_XLS = ".xls";

    /** Logical keys for header label map (camelCase). */
    public static final String KEY_HEADER_COUNTRY = "country";
    public static final String KEY_HEADER_COUNTRY_CODE = "countryCode";
    public static final String KEY_HEADER_DIVISION = "division";
    public static final String KEY_HEADER_DIVISION_CODE = "divisionCode";
    public static final String KEY_HEADER_DISTRICT = "district";
    public static final String KEY_HEADER_DISTRICT_CODE = "districtCode";
    public static final String KEY_HEADER_CHIEFDOM = "chiefdom";
    public static final String KEY_HEADER_CHIEFDOM_CODE = "chiefdomCode";
    public static final String KEY_HEADER_VILLAGE = "village";
    public static final String KEY_HEADER_VILLAGE_CODE = "villageCode";
    public static final String KEY_HEADER_SUB_VILLAGE = "subVillage";
    public static final String KEY_HEADER_SUB_VILLAGE_CODE = "subVillageCode";
    public static final String KEY_HEADER_COUNTY = "county";
    public static final String KEY_HEADER_SUB_COUNTY = "subCounty";

    /** Display value map keys for region hierarchy (used in country displayValues JSON). */
    public static final String DISPLAY_KEY_REGION = "region";
    public static final String DISPLAY_KEY_DIVISION = "division";
    public static final String DISPLAY_KEY_DISTRICT = "district";
    public static final String DISPLAY_KEY_CHIEFDOM = "chiefdom";
    public static final String DISPLAY_KEY_VILLAGE = "village";
    public static final String DISPLAY_KEY_SUB_VILLAGE = "subVillage";
    public static final String DISPLAY_KEY_COUNTY = "county";
    public static final String DISPLAY_KEY_SUB_COUNTY = "subCounty";
    /** Key for singular label in display value entry (e.g. "s": "Country"). */
    public static final String DISPLAY_KEY_SINGULAR = "s";
    /** Key for code label in display value entry (e.g. "code": "Country code"). */
    public static final String DISPLAY_KEY_CODE = "code";
    /** Key for plural label in display value entry (e.g. "p": "Countries"). */
    public static final String DISPLAY_KEY_PLURAL = "p";

    /** Form name for Division organization (matches common-service Constants.FORM_NAME_DIVISION). */
    public static final String FORM_NAME_DIVISION = "division";

    /** Suffix for code column headers in export (e.g. "District" -> "District code"). */
    public static final String HEADER_CODE_SUFFIX = " code";

    public static final int ZERO = 0;
    public static final int THREE = 3;
    public static final int LAZY_COLLECTION_BATCH_SIZE = 25;
    public static final int FOUR = 4;
    public static final int NINE = 9;
    public static final int TEN = 10;
    public static final String DEFAULT_FORM_INPUT = "{\"time\":1735901698841,\"formLayout\":[{\"id\":\"other1735891043228\",\"viewType\":\"CardView\",\"title\":\"Other\",\"familyOrder\":0},{\"id\":\"TestedOn\",\"viewType\":\"DatePicker\",\"title\":\"Tested On\",\"fieldName\":\"TestedOn\",\"family\":\"other1735891043228\",\"isMandatory\":true,\"isEnabled\":true,\"visibility\":\"visible\",\"isDefault\":false,\"disableFutureDate\":true,\"minDays\":null,\"maxDays\":null,\"isDeletable\":false,\"orderId\":1},{\"id\":\"%s\",\"viewType\":\"EditText\",\"title\":\"Result\",\"fieldName\":\"%s\",\"family\":\"other1735891043228\",\"isMandatory\":true,\"isEnabled\":true,\"isResult\":true,\"visibility\":\"visible\",\"hint\":\"\",\"errorMessage\":\"\",\"inputType\":2,\"isDefault\":false,\"orderId\":2,\"code\":null,\"url\":null,\"resource\":\"Quantity\",\"condition\":null,\"minValue\":null,\"maxValue\":null,\"unitList\":[{\"name\":\"mg/dL\",\"id\":\"mg/dL\"},{\"name\":\"mcmol/L\",\"id\":\"mcmol/L\"},{\"name\":\"pg/mL\",\"id\":\"pg/mL\"},{\"name\":\"mg/24 hrs\",\"id\":\"mg/24 hrs\"},{\"name\":\"mmol/L\",\"id\":\"mmol/L\"},{\"name\":\"mg/g\",\"id\":\"mg/g\"},{\"name\":\"g/dL\",\"id\":\"g/dL\"},{\"name\":\"mU/L\",\"id\":\"mU/L\"},{\"name\":\"mug/dL\",\"id\":\"mug/dL\"},{\"name\":\"U/L\",\"id\":\"U/L\"},{\"name\":\"mmol/mol\",\"id\":\"mmol/mol\"},{\"name\":\"ng/dL\",\"id\":\"ng/dL\"},{\"name\":\"mEq/L\",\"id\":\"mEq/L\"},{\"name\":\"%%\",\"id\":\"%%\"},{\"name\":\"mU/mL\",\"id\":\"mU/mL\"},{\"name\":\"mg/mg\",\"id\":\"mg/mg\"}]}]}";
}

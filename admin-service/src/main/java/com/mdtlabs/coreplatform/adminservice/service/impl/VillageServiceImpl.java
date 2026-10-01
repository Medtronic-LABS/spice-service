package com.mdtlabs.coreplatform.adminservice.service.impl;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

import com.mdtlabs.coreplatform.commonservice.common.ErrorConstants;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO;
import org.apache.commons.lang3.StringUtils;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFCell;
import org.apache.poi.xssf.usermodel.XSSFRow;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.mdtlabs.coreplatform.adminservice.AdminConstants;
import com.mdtlabs.coreplatform.adminservice.model.dto.RegionUploadResult;
import com.mdtlabs.coreplatform.adminservice.apiinterface.UserServiceApiInterface;
import com.mdtlabs.coreplatform.adminservice.repository.DistrictRepository;
import com.mdtlabs.coreplatform.adminservice.repository.DivisionRepository;
import com.mdtlabs.coreplatform.adminservice.repository.ChiefdomRepository;
import com.mdtlabs.coreplatform.adminservice.repository.CountryRepository;
import com.mdtlabs.coreplatform.adminservice.repository.VillageRepository;
import com.mdtlabs.coreplatform.adminservice.repository.SubVillageRepository;
import com.mdtlabs.coreplatform.adminservice.service.VillageService;
import com.mdtlabs.coreplatform.adminservice.service.SubVillageService;
import com.mdtlabs.coreplatform.adminservice.service.CountryService;
import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.adminservice.constants.FieldConstants;
import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.commonservice.common.exception.SpiceValidation;
import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.District;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Division;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Organization;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Chiefdom;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Country;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Village;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.SubVillage;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ProgramOrganizerUserSummaryDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.CountryDTO;
import com.mdtlabs.coreplatform.commonservice.common.repository.OrganizationRepository;
import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;

/**
 * <p>
 * The VillageServiceImpl class is a service implementation that handles the uploading and downloading of a file.
 * </p>
 *
 * @author Divya S
 */
@Service
public class VillageServiceImpl implements VillageService {

    private final ChiefdomRepository chiefdomRepository;

    private final CountryRepository countryRepository;

    private final DistrictRepository districtRepository;

    private final DivisionRepository divisionRepository;

    private final OrganizationRepository organizationRepository;

    private final SubVillageRepository subVillageRepository;

    private final VillageRepository villageRepository;

    private final SubVillageService subVillageService;

    private final RedisTemplate<String, Map<Long, List<Long>>> redisTemplate;

    private final CountryService countryService;

    private final StringRedisTemplate stringRedisTemplate;

    private final UserServiceApiInterface userServiceApiInterface;

    /** Display value map keys for community hierarchy (region, division, district, chiefdom, village, subVillage). */
    private static final String[] DISPLAY_VALUE_KEYS_COMMUNITY =
            new String[]{AdminConstants.DISPLAY_KEY_REGION, AdminConstants.DISPLAY_KEY_DIVISION, AdminConstants.DISPLAY_KEY_DISTRICT,
                    AdminConstants.DISPLAY_KEY_CHIEFDOM, AdminConstants.DISPLAY_KEY_VILLAGE, AdminConstants.DISPLAY_KEY_SUB_VILLAGE};
    /** Display value map keys for non-community hierarchy (region, county, subCounty, village). */
    private static final String[] DISPLAY_VALUE_KEYS_NON_COMMUNITY =
            new String[]{AdminConstants.DISPLAY_KEY_REGION, AdminConstants.DISPLAY_KEY_COUNTY,
                    AdminConstants.DISPLAY_KEY_SUB_COUNTY, AdminConstants.DISPLAY_KEY_VILLAGE};
    private static final String IDX_DISTRICT_CODE_GLOBAL = "district_code_active_uidx";
    private static final String IDX_DISTRICT_CODE_DIVISION = "district_code_division_active_uidx";
    private static final String IDX_DIVISION_CODE_COUNTRY = "division_code_country_active_uidx";
    private static final String IDX_CHIEFDOM_CODE_DISTRICT = "chiefdom_code_district_active_uidx";
    private static final String IDX_VILLAGE_CODE_CHIEFDOM = "village_code_chiefdom_active_uidx";
    private static final String IDX_SUB_VILLAGE_CODE_VILLAGE = "sub_village_code_village_active_uidx";

    /**
     * Thread-safe counters for one upload. {@code matched} and {@code created} increment on
     * every entity touch (each spreadsheet row × district/chiefdom/village/sub-village),
     * not distinct IDs. A 1000-row re-upload of one district therefore reports
     * {@code matched} in the thousands. Use {@code created == 0} as the idempotent
     * re-upload signal; do not treat the numbers as a census of locations.
     */
    private static final class UploadStats {
        private final AtomicInteger matched = new AtomicInteger();
        private final AtomicInteger created = new AtomicInteger();
        private final Map<String, String> seenParentCodes = new ConcurrentHashMap<>();

        void matched() {
            matched.incrementAndGet();
        }

        void created() {
            created.incrementAndGet();
        }

        /**
         * @return false when another row already used this (parent, code) with a different name
         */
        boolean claimParentCode(String scopeKey, String name) {
            String previous = seenParentCodes.putIfAbsent(scopeKey, name);
            return previous == null || previous.equalsIgnoreCase(name);
        }

        RegionUploadResult toResult() {
            return new RegionUploadResult(matched.get(), created.get());
        }
    }

    private record HandleDistrictRequest(
            String countryName, String districtName, String districtCode, Long countryId,
            Long divisionId, String divisionName,
            Map<String, Map<String, Map<String, Object>>> countryDistrict,
            Map<String, Map<String, Map<String, Object>>> countryDivision,
            boolean isCommunity) {}

    private record HandleVillageRequest(
            String districtName, String chiefdomName, String villageName, String villageCode,
            Long countryId, Long districtId, Long chiefdomId,
            Map<String, Map<String, Map<String, Object>>> chiefdomVillage,
            boolean isCommunity) {}

    private record UploadContext(
            boolean isCommunity, Map<String, String> headerLabels, Map<String, Long> countryMap,
            Map<String, Map<String, Map<String, Object>>> countryDistrict,
            Map<String, Map<String, Map<String, Object>>> countryDivision,
            Map<String, Map<String, Map<String, Object>>> districtChiefdom,
            Map<String, Map<String, Map<String, Object>>> chiefdomVillage,
            Map<Long, Object> subVillageLocks,
            UploadStats stats) {}

    public VillageServiceImpl(ChiefdomRepository chiefdomRepository, CountryRepository countryRepository,
            DistrictRepository districtRepository, DivisionRepository divisionRepository,
            OrganizationRepository organizationRepository, SubVillageRepository subVillageRepository,
            VillageRepository villageRepository, SubVillageService subVillageService,
            RedisTemplate<String, Map<Long, List<Long>>> redisTemplate, CountryService countryService, StringRedisTemplate stringRedisTemplate,
            UserServiceApiInterface userServiceApiInterface) {
        this.chiefdomRepository = chiefdomRepository;
        this.countryRepository = countryRepository;
        this.districtRepository = districtRepository;
        this.divisionRepository = divisionRepository;
        this.organizationRepository = organizationRepository;
        this.subVillageRepository = subVillageRepository;
        this.villageRepository = villageRepository;
        this.subVillageService = subVillageService;
        this.redisTemplate = redisTemplate;
        this.countryService = countryService;
        this.stringRedisTemplate = stringRedisTemplate;
        this.userServiceApiInterface = userServiceApiInterface;
    }

    /** Max number of country display-value entries to cache to avoid repeated getCountryDetails calls. */
    private static final int DISPLAY_VALUES_CACHE_MAX_SIZE = 500;
    /** Cache of countryId -> display values map for header validation (reduces service calls on frequent uploads). */
    private static final ConcurrentHashMap<Long, Map<String, Object>> DISPLAY_VALUES_CACHE = new ConcurrentHashMap<>();

    /**
     * Redis upload-lock TTL. Refreshed by a heartbeat while processing so large uploads
     * can run longer than this window without losing duplicate protection.
     * Override via {@code region.upload.lock-ttl-minutes} (default 10).
     */
    @Value("${region.upload.lock-ttl-minutes:10}")
    private long uploadLockTtlMinutes = 10;

    /**
     * How often to refresh the Redis upload lock while processing.
     * Must stay below the lock TTL. Override via {@code region.upload.lock-heartbeat-minutes} (default 3).
     */
    @Value("${region.upload.lock-heartbeat-minutes:3}")
    private long uploadLockHeartbeatMinutes = 3;

    /**
     * Max wait for the upload executor to terminate after shutdown (unrelated to Redis lock TTL).
     * Override via {@code region.upload.executor-await-minutes} (default 120).
     */
    @Value("${region.upload.executor-await-minutes:120}")
    private long uploadExecutorAwaitMinutes = 120;

    /**
     * Fixed pool size for parallel region upload.
     * Override via {@code region.upload.thread-pool-size} (default 10).
     * Field default keeps unit tests (no Spring @Value) behaving like production defaults.
     */
    @Value("${region.upload.thread-pool-size:10}")
    private int uploadThreadPoolSize = 10;

    /**
     * Approximate number of parsed upload rows per parallel chunk.
     * Override via {@code region.upload.chunk-size} (default 1000).
     */
    @Value("${region.upload.chunk-size:1000}")
    private int uploadChunkSize = 1000;

    /**
     * Clears the display-values cache. For use in tests to isolate call-count verification; avoid in production code.
     */
    public static void clearDisplayValuesCache() {
        DISPLAY_VALUES_CACHE.clear();
    }

    /**
     * Populates metadata maps with region details.
     * <p>
     * This method retrieves region details from the repository and populates four maps with hierarchical geographical data:
     * countries, districts within countries, chiefdoms within districts, and villages within chiefdoms. It ensures that each
     * map contains unique entries and establishes parent-child relationships between different administrative levels by setting
     * parent tenant IDs where applicable.
     * </p>
     * <p>
     * The method iterates over each region detail, checking and inserting data into the respective maps. For countries, it checks
     * if the country already exists in the countryDistrict map; if not, it adds the country. Similar checks and insertions are done
     * for districts, chiefdoms, and villages. Additionally, it sets the parent tenant ID for districts, chiefdoms, and villages to
     * maintain the hierarchy.
     * </p>
     *
     * @param country          A map to hold country names and their corresponding IDs.
     * @param countryDistrict  A map to hold country names as keys and another map as value, which contains district names and their IDs.
     * @param districtChiefdom A map to hold district names as keys and another map as value, which contains chiefdom names and their IDs.
     * @param chiefdomVillage  A map to hold chiefdom names as keys and another map as value, which contains village names and their IDs.
     */
    private void setMetaData(Map<String, Long> country,
                             Map<String, Map<String, Map<String, Object>>> countryDistrict,
                             Map<String, Map<String, Map<String, Object>>> countryDivision,
                             Map<String, Map<String, Map<String, Object>>> divisionDistrict,
                             Map<String, Map<String, Map<String, Object>>> districtChiefdom,
                             Map<String, Map<String, Map<String, Object>>> chiefdomVillage) {

        List<Map<String, Object>> regionDetails = villageRepository.getRegionDetails();
        if (!regionDetails.isEmpty()) {
            regionDetails.forEach(details -> {
                String countryName = String.valueOf(details.get(AdminConstants.KEY_COUNTRY_NAME)).toLowerCase();
                String districtName = String.valueOf(details.get(AdminConstants.KEY_DISTRICT_NAME)).toLowerCase();
                String chiefdomName = String.valueOf(details.get(AdminConstants.KEY_CHIEFDOM_NAME)).toLowerCase();
                String villageName = String.valueOf(details.get(AdminConstants.KEY_VILLAGE_NAME)).toLowerCase();
                Object divisionNameObj = details.get(AdminConstants.KEY_DIVISION_NAME);
                String divisionName = Objects.nonNull(divisionNameObj) && StringUtils.isNotBlank(String.valueOf(divisionNameObj))
                        ? String.valueOf(divisionNameObj).toLowerCase() : null;

                // Handle Country
                countryDistrict.computeIfAbsent(countryName, k -> new ConcurrentHashMap<>());
                country.computeIfAbsent(countryName, k -> Long.valueOf(String.valueOf(details.get(AdminConstants.KEY_COUNTRY_ID))));

                // Handle Division (for upload metadata and re-upload; districts with null division_id still in countryDistrict)
                if (divisionName != null && Objects.nonNull(details.get(AdminConstants.KEY_DIVISION_ID))) {
                    countryDivision.computeIfAbsent(countryName, k -> new ConcurrentHashMap<>()).computeIfAbsent(divisionName, k -> {
                        Map<String, Object> divisionInfo = new HashMap<>();
                        divisionInfo.put(FieldConstants.ID, Long.valueOf(String.valueOf(details.get(AdminConstants.KEY_DIVISION_ID))));
                        divisionInfo.put(FieldConstants.CODE, Objects.nonNull(details.get(AdminConstants.KEY_DIVISION_CODE)) ? details.get(AdminConstants.KEY_DIVISION_CODE) : Constants.EMPTY);
                        divisionInfo.put(AdminConstants.KEY_PARENT_TENANT_ID, Long.valueOf(String.valueOf(details.get(AdminConstants.KEY_COUNTRY_TENANT_ID))));
                        if (Objects.nonNull(details.get(AdminConstants.KEY_DIVISION_TENANT_ID))) {
                            divisionInfo.put(AdminConstants.KEY_DIVISION_TENANT_ID, Long.valueOf(String.valueOf(details.get(AdminConstants.KEY_DIVISION_TENANT_ID))));
                        }
                        return divisionInfo;
                    });
                }

                // Handle District (include districts with null division_id for re-upload)
                if (Objects.nonNull(details.get(AdminConstants.KEY_DISTRICT_NAME))) {
                    countryDistrict.get(countryName).computeIfAbsent(districtName, k -> {
                        Map<String, Object> districtInfo = new HashMap<>();
                        districtInfo.put(FieldConstants.ID, Long.valueOf(String.valueOf(details.get(AdminConstants.KEY_DISTRICT_ID))));
                        districtInfo.put(FieldConstants.CODE, Objects.nonNull(details.get(AdminConstants.KEY_DISTRICT_CODE)) ? details.get(AdminConstants.KEY_DISTRICT_CODE) : Constants.EMPTY);
                        districtInfo.put(AdminConstants.KEY_PARENT_TENANT_ID, Long.valueOf(String.valueOf(details.get(AdminConstants.KEY_COUNTRY_TENANT_ID))));
                        if (Objects.nonNull(details.get(AdminConstants.KEY_DIVISION_ID))) {
                            districtInfo.put(AdminConstants.KEY_DIVISION_ID, Long.valueOf(String.valueOf(details.get(AdminConstants.KEY_DIVISION_ID))));
                        }
                        return districtInfo;
                    });
                    if (Objects.nonNull(details.get(AdminConstants.KEY_DIVISION_ID))) {
                        Map<String, Object> existing = countryDistrict.get(countryName).get(districtName);
                        if (existing != null) {
                            existing.put(AdminConstants.KEY_DIVISION_ID, Long.valueOf(String.valueOf(details.get(AdminConstants.KEY_DIVISION_ID))));
                        }
                    }
                    if (divisionName != null) {
                        divisionDistrict.computeIfAbsent(divisionName, k -> new ConcurrentHashMap<>()).computeIfAbsent(districtName, k -> {
                            Map<String, Object> districtInfo = new HashMap<>();
                            districtInfo.put(FieldConstants.ID, Long.valueOf(String.valueOf(details.get(AdminConstants.KEY_DISTRICT_ID))));
                            districtInfo.put(FieldConstants.CODE, Objects.nonNull(details.get(AdminConstants.KEY_DISTRICT_CODE)) ? details.get(AdminConstants.KEY_DISTRICT_CODE) : Constants.EMPTY);
                            districtInfo.put(AdminConstants.KEY_PARENT_TENANT_ID, Objects.nonNull(details.get(AdminConstants.KEY_DIVISION_TENANT_ID)) ? Long.valueOf(String.valueOf(details.get(AdminConstants.KEY_DIVISION_TENANT_ID))) : Long.valueOf(String.valueOf(details.get(AdminConstants.KEY_COUNTRY_TENANT_ID))));
                            districtInfo.put(AdminConstants.KEY_DIVISION_ID, Long.valueOf(String.valueOf(details.get(AdminConstants.KEY_DIVISION_ID))));
                            return districtInfo;
                        });
                    }
                }

                // Handle Chiefdom
                if (Objects.nonNull(details.get(AdminConstants.KEY_CHIEFDOM_NAME))) {
                    districtChiefdom.computeIfAbsent(districtName, k -> new ConcurrentHashMap<>())
                            .computeIfAbsent(chiefdomName, k -> {
                                Map<String, Object> chiefdomInfo = new HashMap<>();
                                chiefdomInfo.put(FieldConstants.ID, Long.valueOf(String.valueOf(details.get(AdminConstants.KEY_CHIEFDOM_ID))));
                                chiefdomInfo.put(FieldConstants.CODE, Objects.nonNull(details.get(AdminConstants.KEY_CHIEFDOM_CODE)) ? details.get(AdminConstants.KEY_CHIEFDOM_CODE) : "");
                                chiefdomInfo.put(AdminConstants.KEY_PARENT_TENANT_ID, Long.valueOf(String.valueOf(details.get(AdminConstants.KEY_DISTRICT_TENANT_ID))));
                                return chiefdomInfo;
                            });
                }

                // Handle Village
                if (Objects.nonNull(details.get(AdminConstants.KEY_VILLAGE_NAME))) {
                    chiefdomVillage.computeIfAbsent(districtName.toLowerCase() + "|" + chiefdomName.toLowerCase(), k -> new ConcurrentHashMap<>())
                            .computeIfAbsent(villageName, k -> {
                                Map<String, Object> villageInfo = new HashMap<>();
                                villageInfo.put(FieldConstants.ID, Long.valueOf(String.valueOf(details.get(AdminConstants.KEY_VILLAGE_ID))));
                                villageInfo.put(FieldConstants.CODE, Objects.nonNull(details.get(AdminConstants.KEY_VILLAGE_CODE)) ? details.get(AdminConstants.KEY_VILLAGE_CODE) : "");
                                villageInfo.put(AdminConstants.KEY_PARENT_TENANT_ID, Long.valueOf(String.valueOf(details.get(AdminConstants.KEY_CHIEFDOM_TENANT_ID))));
                                return villageInfo;
                            });
                }
            });
        }
    }

    private void validateUploadFile(MultipartFile file, Long countryId) {
        if (Objects.isNull(file) || file.isEmpty()) {
            Logger.logError(AdminConstants.MSG_FILE_EMPTY_OR_NULL);
            throw new DataNotFoundException(10003);
        }
        if (Objects.nonNull(countryId) && countryId <= 0) {
            Logger.logError(AdminConstants.INVALID_COUNTRY_ID_MESSAGE + ": " + countryId);
            throw new BadRequestException(1001, AdminConstants.INVALID_COUNTRY_ID_MESSAGE);
        }
        String contentType = file.getContentType();
        String fileName = file.getOriginalFilename();
        boolean isValidContentType = Objects.nonNull(contentType)
                && (contentType.equals(AdminConstants.CONTENT_TYPE_XLSX) || contentType.equals(AdminConstants.CONTENT_TYPE_XLS));
        boolean isValidExtension = Objects.nonNull(fileName)
                && (fileName.endsWith(AdminConstants.FILE_EXT_XLSX) || fileName.endsWith(AdminConstants.FILE_EXT_XLS));
        if (!isValidContentType && !isValidExtension) {
            Logger.logError("Invalid file type: " + contentType + ", filename: " + fileName);
            throw new DataNotFoundException(10003);
        }
    }

    private XSSFSheet openFirstSheet(XSSFWorkbook workbook) {
        if (workbook.getNumberOfSheets() == 0) {
            Logger.logError(AdminConstants.MSG_EXCEL_NO_SHEETS);
            throw new DataNotFoundException(10003);
        }
        XSSFSheet sheet = workbook.getSheetAt(0);
        if (Objects.isNull(sheet)) {
            Logger.logError(AdminConstants.MSG_FIRST_SHEET_NULL);
            throw new DataNotFoundException(10003);
        }
        return sheet;
    }

    private UploadContext buildUploadContext(List<String> appTypes, XSSFSheet sheet, Long countryId, DataFormatter formatter) {
        Map<String, Long> countryMap = new ConcurrentHashMap<>();
        Map<String, Map<String, Map<String, Object>>> countryDistrict = new ConcurrentHashMap<>();
        Map<String, Map<String, Map<String, Object>>> countryDivision = new ConcurrentHashMap<>();
        Map<String, Map<String, Map<String, Object>>> divisionDistrict = new ConcurrentHashMap<>();
        Map<String, Map<String, Map<String, Object>>> districtChiefdom = new ConcurrentHashMap<>();
        Map<String, Map<String, Map<String, Object>>> chiefdomVillage = new ConcurrentHashMap<>();
        setMetaData(countryMap, countryDistrict, countryDivision, divisionDistrict, districtChiefdom, chiefdomVillage);
        boolean isCommunity = appTypes.stream().allMatch(Constants.APP_TYPE_COMMUNITY::equals);
        Map<String, String> headerLabels = validateSheetHeadersAndGetHeaderLabels(sheet, countryId, isCommunity, formatter);
        // Per-upload map so concurrent uploads never clear each other's per-village locks.
        Map<Long, Object> subVillageLocks = new ConcurrentHashMap<>();
        return new UploadContext(isCommunity, headerLabels, countryMap, countryDistrict, countryDivision,
                districtChiefdom, chiefdomVillage, subVillageLocks, new UploadStats());
    }

    private record UploadRowData(int rowNum, Map<String, String> rowMap) {}

    /**
     * Performance: parse the sheet on one thread (Apache POI XSSF is not thread-safe), then process
     * row chunks in parallel on a fixed thread pool so large uploads (~138k rows) finish faster
     * without changing validation or persistence rules.
     */
    private void processUploadRows(XSSFSheet sheet, DataFormatter formatter, UploadContext context) {
        List<UploadRowData> rows = collectUploadRows(sheet, formatter);
        if (rows.isEmpty()) {
            return;
        }

        int poolSize = Math.max(1, uploadThreadPoolSize);
        int chunkSize = Math.max(1, uploadChunkSize);
        int chunkCount = (int) Math.ceil((double) rows.size() / chunkSize);
        Logger.logInfo("Processing " + rows.size() + " upload rows in " + chunkCount
                + " chunk(s) of ~" + chunkSize + " using fixed pool of " + poolSize + " thread(s)");

        // Fixed pool caps DB/connection pressure vs creating one thread per chunk.
        ExecutorService executor = Executors.newFixedThreadPool(poolSize);
        try {
            List<Future<?>> futures = new ArrayList<>(chunkCount);
            for (int i = 0; i < rows.size(); i += chunkSize) {
                int end = Math.min(i + chunkSize, rows.size());
                // Copy the subList so workers do not share a live view of the backing list.
                List<UploadRowData> batch = new ArrayList<>(rows.subList(i, end));
                futures.add(executor.submit(() -> processUploadRowBatch(batch, context)));
            }
            // Wait for every chunk; log failures so one bad chunk does not abort the upload.
            for (Future<?> future : futures) {
                try {
                    future.get();
                } catch (ExecutionException e) {
                    Throwable cause = e.getCause();
                    Logger.logError("Upload chunk failed (continuing remaining chunks): "
                            + (cause != null ? cause.getMessage() : e.getMessage()));
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            Logger.logError("Upload processing interrupted: " + e.getMessage());
            throw new DataNotFoundException(10003);
        } finally {
            executor.shutdown();
            try {
                if (!executor.awaitTermination(Math.max(1, uploadExecutorAwaitMinutes), TimeUnit.MINUTES)) {
                    executor.shutdownNow();
                }
            } catch (InterruptedException ie) {
                executor.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }
    }

    /**
     * Single-threaded POI read: materialize cell values into plain maps before parallel work.
     */
    private List<UploadRowData> collectUploadRows(XSSFSheet sheet, DataFormatter formatter) {
        List<UploadRowData> rows = new ArrayList<>();
        Row headerRow = sheet.getRow(AdminConstants.ZERO);
        int numColumns = headerRow != null ? headerRow.getLastCellNum() : 0;
        for (Row row : sheet) {
            if (row.getRowNum() == 0 || row.getLastCellNum() == -1) {
                continue;
            }
            rows.add(new UploadRowData(row.getRowNum(), buildRowMap(row, headerRow, numColumns, formatter)));
        }
        return rows;
    }

    /**
     * Processes one chunk; per-row errors are logged so a single bad row does not fail the chunk.
     */
    private void processUploadRowBatch(List<UploadRowData> batch, UploadContext context) {
        for (UploadRowData rowData : batch) {
            try {
                processParsedUploadRow(rowData.rowNum(), rowData.rowMap(), context);
            } catch (Exception e) {
                Logger.logError("Invalid data at row " + rowData.rowNum() + ": " + e.getMessage());
            }
        }
    }

    private Map<String, String> buildRowMap(Row row, Row headerRow, int numColumns, DataFormatter formatter) {
        Map<String, String> rowMap = new HashMap<>();
        for (int colIndex = 0; colIndex < numColumns; colIndex++) {
            Cell cell = row.getCell(colIndex);
            String header = getHeaderFromRowAndColumn(headerRow, colIndex, formatter);
            String cellValue = cell != null ? formatter.formatCellValue(cell).strip() : "";
            rowMap.put(header, cellValue);
        }
        return rowMap;
    }

    private void processParsedUploadRow(int rowNum, Map<String, String> rowMap, UploadContext context) {
        ParsedUploadRow parsed = parseUploadRow(rowMap, context);
        if (!parsed.validCodes()) {
            recordIssue(rowNum, "blank or invalid district/chiefdom/village code");
            return;
        }
        if (!isValidName(parsed.chiefdomName(), parsed.villageName(), parsed.districtName())) {
            recordIssue(rowNum, "invalid district/chiefdom/village name");
            return;
        }
        if (StringUtils.isEmpty(parsed.countryName()) || StringUtils.isEmpty(parsed.districtName())
                || StringUtils.isEmpty(parsed.chiefdomName()) || StringUtils.isEmpty(parsed.villageName())) {
            recordIssue(rowNum, "required field(s) missing");
            throw new DataNotFoundException(10001);
        }
        Long resolvedCountryId = context.countryMap().get(parsed.countryName().toLowerCase());
        if (Objects.isNull(resolvedCountryId)) {
            recordIssue(rowNum, "country '" + parsed.countryName() + "' not found");
            throw new DataNotFoundException(10001);
        }
        if (context.isCommunity()) {
            updateCountryRegionCodeFromUpload(resolvedCountryId, parsed.countryName(), parsed.countryCode(), rowNum);
        }
        persistHierarchyFromUploadRow(parsed, context, resolvedCountryId, rowNum);
    }

    private void persistHierarchyFromUploadRow(ParsedUploadRow parsed, UploadContext context, Long resolvedCountryId,
            int rowNum) {
        Long divisionId = null;
        if (context.isCommunity() && (StringUtils.isNotBlank(parsed.divisionName()) || StringUtils.isNotBlank(parsed.divisionCode()))) {
            divisionId = handleDivision(parsed.countryName(), parsed.divisionName(), parsed.divisionCode(),
                    resolvedCountryId, context.countryDivision(), context.isCommunity(), context.stats(), rowNum);
        }
        HandleDistrictRequest districtRequest = new HandleDistrictRequest(parsed.countryName(), parsed.districtName(),
                parsed.districtCode(), resolvedCountryId, divisionId, parsed.divisionName(),
                context.countryDistrict(), context.countryDivision(), context.isCommunity());
        Long districtId = handleDistrict(districtRequest, context.stats(), rowNum);
        if (Objects.isNull(districtId)) {
            return;
        }
        Long chiefdomId = handleChiefdom(parsed.districtName(), parsed.chiefdomName(), parsed.chiefdomCode(),
                districtId, context.districtChiefdom(), context.isCommunity(), resolvedCountryId,
                context.stats(), rowNum);
        if (Objects.isNull(chiefdomId)) {
            return;
        }
        HandleVillageRequest villageRequest = new HandleVillageRequest(parsed.districtName(), parsed.chiefdomName(),
                parsed.villageName(), parsed.villageCode(), resolvedCountryId, districtId, chiefdomId,
                context.chiefdomVillage(), context.isCommunity());
        Long villageId = handleVillage(villageRequest, context.stats(), rowNum);
        if (Objects.nonNull(villageId) && context.isCommunity() && !StringUtils.isEmpty(parsed.subVillageName())) {
            handleSubVillage(parsed.villageName(), parsed.subVillageName(), parsed.subVillageCode(),
                    villageId, resolvedCountryId, districtId, chiefdomId, context.subVillageLocks(),
                    context.stats(), rowNum);
        }
    }

    private record ParsedUploadRow(
            String countryName, String divisionName, String districtName, String chiefdomName, String villageName,
            String divisionCode, String districtCode, String chiefdomCode, String villageCode, String countryCode,
            String subVillageName, String subVillageCode, boolean validCodes) {}

    private ParsedUploadRow parseUploadRow(Map<String, String> rowMap, UploadContext context) {
        if (context.isCommunity()) {
            return parseCommunityUploadRow(rowMap, context.headerLabels());
        }
        return parseNonCommunityUploadRow(rowMap, context.headerLabels());
    }

    private ParsedUploadRow parseCommunityUploadRow(Map<String, String> rowMap, Map<String, String> headerLabels) {
        String countryName = safeStrip(rowMap.get(resolveHeaderLabel(headerLabels, AdminConstants.KEY_HEADER_COUNTRY, AdminConstants.COUNTRY)));
        String countryCode = safeStrip(rowMap.get(resolveHeaderLabel(headerLabels, AdminConstants.KEY_HEADER_COUNTRY_CODE, AdminConstants.COUNTRY_CODE)));
        if (StringUtils.isNotBlank(countryCode)) {
            countryCode = countryCode.trim().toUpperCase();
        }
        String divisionName = safeStrip(rowMap.get(resolveHeaderLabel(headerLabels, AdminConstants.KEY_HEADER_DIVISION, AdminConstants.DIVISION)));
        String divisionCode = safeStrip(rowMap.get(resolveHeaderLabel(headerLabels, AdminConstants.KEY_HEADER_DIVISION_CODE, AdminConstants.DIVISION_CODE)));
        String districtName = safeStrip(rowMap.get(resolveHeaderLabel(headerLabels, AdminConstants.KEY_HEADER_DISTRICT, AdminConstants.DISTRICT)));
        String chiefdomName = safeStrip(rowMap.get(resolveHeaderLabel(headerLabels, AdminConstants.KEY_HEADER_CHIEFDOM, AdminConstants.CHIEFDOM)));
        String villageName = safeStrip(rowMap.get(resolveHeaderLabel(headerLabels, AdminConstants.KEY_HEADER_VILLAGE, AdminConstants.VILLAGE)));
        String districtCode = safeStrip(rowMap.get(resolveHeaderLabel(headerLabels, AdminConstants.KEY_HEADER_DISTRICT_CODE, AdminConstants.DISTRICT_CODE)));
        String chiefdomCode = safeStrip(rowMap.get(resolveHeaderLabel(headerLabels, AdminConstants.KEY_HEADER_CHIEFDOM_CODE, AdminConstants.CHIEFDOM_CODE)));
        String villageCode = safeStrip(rowMap.get(resolveHeaderLabel(headerLabels, AdminConstants.KEY_HEADER_VILLAGE_CODE, AdminConstants.VILLAGE_CODE)));
        String subVillageName = safeStrip(rowMap.get(resolveHeaderLabel(headerLabels, AdminConstants.KEY_HEADER_SUB_VILLAGE, AdminConstants.SUB_VILLAGE)));
        String subVillageCode = safeStrip(rowMap.get(resolveHeaderLabel(headerLabels, AdminConstants.KEY_HEADER_SUB_VILLAGE_CODE, AdminConstants.SUB_VILLAGE_CODE)));
        boolean validCodes = isValidCode(chiefdomCode, villageCode, districtCode);
        return new ParsedUploadRow(countryName, divisionName, districtName, chiefdomName, villageName,
                divisionCode, districtCode, chiefdomCode, villageCode, countryCode, subVillageName, subVillageCode, validCodes);
    }

    private ParsedUploadRow parseNonCommunityUploadRow(Map<String, String> rowMap, Map<String, String> headerLabels) {
        String countryName = safeStrip(rowMap.get(resolveHeaderLabel(headerLabels, AdminConstants.KEY_HEADER_COUNTRY, AdminConstants.COUNTRY)));
        String districtName = safeStrip(rowMap.get(resolveHeaderLabel(headerLabels, AdminConstants.KEY_HEADER_COUNTY, AdminConstants.COUNTY)));
        String chiefdomName = safeStrip(rowMap.get(resolveHeaderLabel(headerLabels, AdminConstants.KEY_HEADER_SUB_COUNTY, AdminConstants.SUB_COUNTY)));
        String villageName = safeStrip(rowMap.get(resolveHeaderLabel(headerLabels, AdminConstants.KEY_HEADER_VILLAGE, AdminConstants.VILLAGE)));
        return new ParsedUploadRow(countryName, null, districtName, chiefdomName, villageName,
                null, null, null, null, null, null, null, true);
    }

    private static String resolveHeaderLabel(Map<String, String> headerLabels, String key, String defaultLabel) {
        if (headerLabels == null || headerLabels.isEmpty()) {
            return defaultLabel;
        }
        String label = headerLabels.get(key);
        return label != null ? label : defaultLabel;
    }

    private static String normalizeRegionCode(String code) {
        return code != null ? code : Constants.EMPTY;
    }

    /**
     * {@inheritDoc}
     * <p>
     * Returns matched-vs-created <em>touch</em> counts so {@code created == 0} shows a
     * re-upload inserted nothing (UHIS-1872). Counts are not distinct location IDs.
     * </p>
     */
    public RegionUploadResult uploadRegionFile(MultipartFile file, List<String> appTypes, Long countryId) {
        validateUploadFile(file, countryId);

        String fingerprint = computeUploadFingerprint(file, countryId);
        String lockKey = "upload:lock:" + fingerprint;
        Duration lockTtl = uploadLockTtl();

        Boolean acquired = stringRedisTemplate.opsForValue()
                .setIfAbsent(lockKey, "PROCESSING", lockTtl);

        if (Boolean.FALSE.equals(acquired)) {
            Logger.logWarn("Duplicate upload request detected and ignored for fingerprint: " + fingerprint);
            throw new BadRequestException(10005, "This file is already being processed. Please wait for it to complete.");
        }

        ScheduledExecutorService lockHeartbeat = startUploadLockHeartbeat(lockKey, lockTtl);
        try (XSSFWorkbook workbook = new XSSFWorkbook(file.getInputStream())) {
            XSSFSheet sheet = openFirstSheet(workbook);
            DataFormatter formatter = new DataFormatter();
            UploadContext context = buildUploadContext(appTypes, sheet, countryId, formatter);
            processUploadRows(sheet, formatter, context);
            redisTemplate.delete(Constants.ORGANIZATION_REDIS_KEY);
            return context.stats().toResult();
        } catch (DataNotFoundException e) {
            // Re-throw DataNotFoundException as-is (e.g., from validateHeaders or row validation)
            throw e;
        } catch (IOException ioException) {
            Logger.logError("Error reading Excel file: " + ioException.getMessage());
            Logger.logError(StringUtil.constructString(ErrorConstants.INVALID_FILE));
            throw new DataNotFoundException(10003);
        } catch (Exception e) {
            Logger.logError("Unexpected error processing file: " + e.getMessage());
            Logger.logError(StringUtil.constructString(ErrorConstants.INVALID_FILE));
            throw new DataNotFoundException(10003);
        } finally {
            stopUploadLockHeartbeat(lockHeartbeat);
            stringRedisTemplate.delete(lockKey);
        }
    }

    private Duration uploadLockTtl() {
        return Duration.ofMinutes(Math.max(1, uploadLockTtlMinutes));
    }

    /**
     * Heartbeat interval kept strictly below the lock TTL so expire() runs before Redis drops the key.
     */
    private Duration uploadLockHeartbeatInterval(Duration lockTtl) {
        Duration configured = Duration.ofMinutes(Math.max(1, uploadLockHeartbeatMinutes));
        Duration maxSafe = lockTtl.dividedBy(2);
        if (maxSafe.isZero() || maxSafe.isNegative()) {
            return Duration.ofSeconds(30);
        }
        return configured.compareTo(maxSafe) <= 0 ? configured : maxSafe;
    }

    private ScheduledExecutorService startUploadLockHeartbeat(String lockKey, Duration lockTtl) {
        Duration interval = uploadLockHeartbeatInterval(lockTtl);
        ScheduledExecutorService heartbeat = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread thread = new Thread(r, "upload-lock-heartbeat");
            thread.setDaemon(true);
            return thread;
        });
        heartbeat.scheduleAtFixedRate(() -> {
            try {
                Boolean renewed = stringRedisTemplate.expire(lockKey, lockTtl);
                if (Boolean.FALSE.equals(renewed)) {
                    Logger.logWarn("Upload lock heartbeat could not renew missing key: " + lockKey);
                }
            } catch (Exception e) {
                Logger.logWarn("Upload lock heartbeat failed for key " + lockKey + ": " + e.getMessage());
            }
        }, interval.toMillis(), interval.toMillis(), TimeUnit.MILLISECONDS);
        return heartbeat;
    }

    private void stopUploadLockHeartbeat(ScheduledExecutorService heartbeat) {
        if (heartbeat == null) {
            return;
        }
        heartbeat.shutdownNow();
        try {
            if (!heartbeat.awaitTermination(5, TimeUnit.SECONDS)) {
                Logger.logWarn("Upload lock heartbeat did not stop within timeout");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private String computeUploadFingerprint(MultipartFile file, Long countryId) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            digest.update(String.valueOf(countryId).getBytes(StandardCharsets.UTF_8));
            byte[] buffer = new byte[8192];
            try (InputStream inputStream = file.getInputStream()) {
                int bytesRead;
                while ((bytesRead = inputStream.read(buffer)) != -1) {
                    digest.update(buffer, 0, bytesRead);
                }
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (Exception e) {
            Logger.logError("Failed to compute upload fingerprint: " + e.getMessage());
            throw new BadRequestException(10006, "Unable to process file.");
        }
    }

    /**
     * Generic method to handle region processing (district or chiefdom)
     * <p>
     * This method provides a unified way to handle both district and chiefdom processing. It ensures that the region data
     * is unique within its parent region (country for district, district for chiefdom). The method checks for duplicates
     * based on the region name and code, and if no duplicates are found, it saves the region entity to the repository.
     * </p>
     * <p>
     * The method performs the following operations:
     * 1. Validates the region data for uniqueness
     * 2. Creates a new organization if needed
     * 3. Saves the region entity (district or chiefdom)
     * 4. Updates the organization with the region ID
     * 5. Updates the region maps for future reference
     * </p>
     *
     * @param regionType The type of region being processed (district or chiefdom)
     * @param parentName The name of the parent region (country for district, district for chiefdom)
     * @param regionName The name of the region to be processed
     * @param regionCode The code of the region to be processed
     * @param parentId The ID of the parent region
     * @param regionMap The map containing existing regions
     * @param isCommunity Flag indicating if this is a community-based application
     * @param countryId The ID of the country
     * @return The ID of the processed or newly created region, or null if a duplicate was found
     */
    private Long handleRegion(String regionType, String parentName, String regionName, String regionCode,
                             Long parentId, Map<String, Map<String, Map<String, Object>>> regionMap,
                             boolean isCommunity, Long countryId, UploadStats stats, int rowNum) {
        Map<String, Map<String, Object>> regions = regionMap.computeIfAbsent(parentName.toLowerCase(),
                k -> new ConcurrentHashMap<>());
        synchronized (regions) {
            Long mappedId = findRegionIdInMap(regions, regionType, regionName, regionCode, isCommunity, stats, rowNum);
            if (mappedId != null) {
                if (mappedId == Long.MIN_VALUE) {
                    return null;
                }
                markMatched(stats);
                return mappedId;
            }
            if (isCommunity && StringUtils.isNotBlank(regionCode)) {
                Long dbId = findExistingRegionInDb(regionType, regionName, regionCode, parentId, countryId,
                        regions, regionMap, parentName, stats, rowNum);
                if (dbId != null) {
                    if (dbId == Long.MIN_VALUE) {
                        return null;
                    }
                    return dbId;
                }
            }

            Long parentTenantId = getParentTenantId(regions, null);
            if (parentTenantId == null) {
                parentTenantId = resolveParentTenantIdForNewRegion(regionType, parentId);
            }
            if (parentTenantId == null) {
                parentTenantId = parentId;
            }

            Long regionId = insertRegion(regionType, regionName, regionCode, parentId, countryId, isCommunity,
                    parentTenantId, stats, rowNum);
            if (regionId == null) {
                return null;
            }
            updateMap(regions, regionName.toLowerCase(), regionId, regionCode, parentTenantId);
            createMap(regionMap, parentName.toLowerCase(), regionName.toLowerCase(), regionId, regionCode, parentTenantId);
            return regionId;
        }
    }

    /**
     * @return existing id to reuse, or null to keep scanning / insert. Returns {@code -1L} sentinel
     * is not used; conflicts report an issue and return null from {@link #handleRegion}.
     */
    private Long findRegionIdInMap(Map<String, Map<String, Object>> regions, String regionType,
            String regionName, String regionCode, boolean isCommunity, UploadStats stats, int rowNum) {
        Long nameMatchBlankCodeId = null;
        for (Map.Entry<String, Map<String, Object>> entry : regions.entrySet()) {
            String existingRegionName = entry.getKey();
            Map<String, Object> regionInfo = entry.getValue();
            String existingRegionCode = Objects.isNull(regionInfo) ? "" : String.valueOf(regionInfo.get(FieldConstants.CODE));
            boolean codesMatch = regionType.equals(AdminConstants.KEY_DISTRICT_NAME)
                    ? sameDistrictCode(existingRegionCode, regionCode)
                    : existingRegionCode.equals(normalizeRegionCode(regionCode));

            if (!isCommunity) {
                if (existingRegionName.equalsIgnoreCase(regionName)) {
                    return (Long) regionInfo.get(Constants.ID);
                }
                continue;
            }
            if (codesMatch && StringUtils.isNotBlank(existingRegionCode)) {
                if (nameConflictsOnCodeMatch(existingRegionName, regionName, rowNum,
                        regionType.equals(AdminConstants.KEY_DISTRICT_NAME) ? "district" : "chiefdom",
                        regionCode)) {
                    return Long.MIN_VALUE;
                }
                return (Long) regionInfo.get(Constants.ID);
            }
            if (existingRegionName.equalsIgnoreCase(regionName)) {
                if (StringUtils.isBlank(existingRegionCode) || Constants.EMPTY.equals(existingRegionCode)
                        || "null".equalsIgnoreCase(existingRegionCode)) {
                    nameMatchBlankCodeId = (Long) regionInfo.get(Constants.ID);
                } else if (!codesMatch) {
                    recordIssue(rowNum, regionType + " code '" + regionCode
                            + "' conflicts with existing code '" + existingRegionCode + "' for name " + regionName);
                    return Long.MIN_VALUE;
                }
            }
        }
        return nameMatchBlankCodeId;
    }

    private Long findExistingRegionInDb(String regionType, String regionName, String regionCode, Long parentId,
            Long countryId, Map<String, Map<String, Object>> regions,
            Map<String, Map<String, Map<String, Object>>> regionMap, String parentName,
            UploadStats stats, int rowNum) {
        if (regionType.equals(AdminConstants.KEY_DISTRICT_NAME)) {
            District byCode = districtRepository.findByNumericCodeAndIsDeletedFalse(regionCode);
            if (byCode != null) {
                if (!registerExistingDistrictWithoutRenaming(byCode, regionName, regionCode, regions, regionMap,
                        parentName, rowNum)) {
                    return Long.MIN_VALUE;
                }
                markMatched(stats);
                return byCode.getId();
            }
            District byName = districtRepository.findByNameIgnoreCaseAndCountryIdAndIsDeletedFalse(regionName, countryId);
            if (byName != null) {
                if (StringUtils.isNotBlank(byName.getCode()) && !sameDistrictCode(byName.getCode(), regionCode)) {
                    recordIssue(rowNum, "district code '" + regionCode
                            + "' conflicts with stored code '" + byName.getCode() + "' for " + regionName);
                    return Long.MIN_VALUE;
                }
                if (isBlankStoredValue(byName.getCode()) && StringUtils.isNotBlank(regionCode)) {
                    byName.setCode(regionCode);
                    districtRepository.save(byName);
                }
                registerRegionInMaps(regions, regionMap, parentName, byName.getName(), byName.getId(),
                        normalizeRegionCode(byName.getCode()), byName.getTenantId());
                markMatched(stats);
                return byName.getId();
            }
            return null;
        }
        Chiefdom byCode = chiefdomRepository.findByCodeAndDistrictIdAndIsDeletedFalse(regionCode, parentId);
        if (byCode != null) {
            if (nameConflictsOnCodeMatch(byCode.getName(), regionName, rowNum, "chiefdom",
                    regionCode)) {
                return Long.MIN_VALUE;
            }
            if (isBlankStoredValue(byCode.getName()) && StringUtils.isNotBlank(regionName)) {
                byCode.setName(regionName);
                chiefdomRepository.save(byCode);
            }
            String storedName = !isBlankStoredValue(byCode.getName()) ? byCode.getName() : regionName;
            registerRegionInMaps(regions, regionMap, parentName, storedName, byCode.getId(),
                    normalizeRegionCode(byCode.getCode()), byCode.getTenantId());
            markMatched(stats);
            return byCode.getId();
        }
        Chiefdom byName = chiefdomRepository.findByNameIgnoreCaseAndDistrictIdAndIsDeletedFalse(regionName, parentId);
        if (byName != null) {
            if (StringUtils.isNotBlank(byName.getCode()) && !byName.getCode().equals(regionCode)) {
                recordIssue(rowNum, "chiefdom code '" + regionCode
                        + "' conflicts with stored code '" + byName.getCode() + "' for " + regionName);
                return Long.MIN_VALUE;
            }
            if (isBlankStoredValue(byName.getCode()) && StringUtils.isNotBlank(regionCode)) {
                byName.setCode(regionCode);
                chiefdomRepository.save(byName);
            }
            registerRegionInMaps(regions, regionMap, parentName, byName.getName(), byName.getId(),
                    normalizeRegionCode(byName.getCode()), byName.getTenantId());
            markMatched(stats);
            return byName.getId();
        }
        return null;
    }

    /**
     * Code is identity. Never rename a stored district; fill name only when it is blank.
     *
     * @return false when the sheet name conflicts with a non-blank stored name
     */
    private boolean registerExistingDistrictWithoutRenaming(District district, String regionName, String regionCode,
            Map<String, Map<String, Object>> regions, Map<String, Map<String, Map<String, Object>>> regionMap,
            String parentName, int rowNum) {
        if (nameConflictsOnCodeMatch(district.getName(), regionName, rowNum, "district",
                regionCode)) {
            return false;
        }
        if (isBlankStoredValue(district.getName()) && StringUtils.isNotBlank(regionName)) {
            district.setName(regionName);
            districtRepository.save(district);
        }
        String mapName = !isBlankStoredValue(district.getName()) ? district.getName() : regionName;
        String mapCode = !isBlankStoredValue(district.getCode()) ? district.getCode() : regionCode;
        registerRegionInMaps(regions, regionMap, parentName, mapName, district.getId(),
                normalizeRegionCode(mapCode), district.getTenantId());
        return true;
    }

    private void registerRegionInMaps(Map<String, Map<String, Object>> regions,
            Map<String, Map<String, Map<String, Object>>> regionMap, String parentName, String regionName,
            Long regionId, String regionCode, Long parentTenantId) {
        updateMap(regions, regionName.toLowerCase(), regionId, regionCode, parentTenantId);
        createMap(regionMap, parentName.toLowerCase(), regionName.toLowerCase(), regionId, regionCode, parentTenantId);
    }

    private Long insertRegion(String regionType, String regionName, String regionCode, Long parentId, Long countryId,
            boolean isCommunity, Long parentTenantId, UploadStats stats, int rowNum) {
        Organization org = createTenant(regionType, parentTenantId, regionName);
        try {
            Long regionId;
            if (regionType.equals(AdminConstants.KEY_DISTRICT_NAME)) {
                District savedDistrict = saveNewDistrictCatchingCodeConflict(
                        isCommunity
                                ? new District(regionName, regionCode, countryId, org.getId())
                                : new District(regionName, countryId, org.getId()),
                        regionCode, regionName);
                if (savedDistrict == null) {
                    District existing = StringUtils.isNotBlank(regionCode)
                            ? districtRepository.findByNumericCodeAndIsDeletedFalse(regionCode) : null;
                    if (existing != null) {
                        if (nameConflictsOnCodeMatch(existing.getName(), regionName, rowNum, "district", regionCode)) {
                            discardOrphanOrganization(org);
                            return null;
                        }
                        reuseExistingTenant(org, existing.getId(), existing.getTenantId());
                        markMatched(stats);
                        return existing.getId();
                    }
                    discardOrphanOrganization(org);
                    recordIssue(rowNum, "district code '" + regionCode + "' already exists");
                    return null;
                }
                regionId = savedDistrict.getId();
            } else {
                regionId = saveNewChiefdomCatchingCodeConflict(
                        isCommunity
                                ? new Chiefdom(regionName, regionCode, countryId, parentId, org.getId())
                                : new Chiefdom(regionName, countryId, parentId, org.getId()),
                        regionCode, parentId);
                if (regionId == null) {
                    Chiefdom existing = chiefdomRepository.findByCodeAndDistrictIdAndIsDeletedFalse(regionCode, parentId);
                    if (existing != null && nameConflictsOnCodeMatch(existing.getName(), regionName, rowNum,
                            "chiefdom", regionCode)) {
                        discardOrphanOrganization(org);
                        return null;
                    }
                    if (existing != null) {
                        reuseExistingTenant(org, existing.getId(), existing.getTenantId());
                        markMatched(stats);
                        return existing.getId();
                    }
                    discardOrphanOrganization(org);
                    return null;
                }
            }
            updateOrganization(org, regionId);
            markCreated(stats);
            return regionId;
        } catch (DataIntegrityViolationException ex) {
            discardOrphanOrganization(org);
            throw ex;
        }
    }

    /**
     * After a unique-index race, keep the stored entity's tenant. Delete the org created
     * for the failed insert; only link it if the existing row has no tenant.
     */
    private void reuseExistingTenant(Organization createdOrg, Long existingFormDataId, Long existingTenantId) {
        if (existingTenantId != null) {
            discardOrphanOrganization(createdOrg);
            return;
        }
        if (createdOrg != null && existingFormDataId != null) {
            updateOrganization(createdOrg, existingFormDataId);
        }
    }

    private void discardOrphanOrganization(Organization createdOrg) {
        if (createdOrg == null || createdOrg.getId() == null) {
            return;
        }
        try {
            organizationRepository.deleteById(createdOrg.getId());
        } catch (Exception e) {
            Logger.logWarn("Could not delete orphan organization " + createdOrg.getId() + ": " + e.getMessage());
        }
    }

    /**
     * Handles the processing of a district entity. When divisionId is non-null, supports re-upload: finds existing
     * district (including those with null division_id) and updates division_id; otherwise creates new district with divisionId.
     */
    private Long handleDistrict(HandleDistrictRequest request, UploadStats stats, int rowNum) {
        if (request.isCommunity() && StringUtils.isNotBlank(request.districtCode())
                && stats != null && !stats.claimParentCode("district|" + request.districtCode(), request.districtName())) {
            recordIssue(rowNum, "duplicate district code '" + request.districtCode()
                    + "' with a different name in this file");
            return null;
        }
        if (request.divisionId() == null) {
            return handleRegion(AdminConstants.KEY_DISTRICT_NAME, request.countryName(), request.districtName(),
                    request.districtCode(), request.countryId(), request.countryDistrict(),
                    request.isCommunity(), request.countryId(), stats, rowNum);
        }
        String countryKey = request.countryName().toLowerCase();
        Map<String, Map<String, Object>> districts = request.countryDistrict()
                .computeIfAbsent(countryKey, k -> new ConcurrentHashMap<>());
        synchronized (districts) {
            Long existingDistrictId = findExistingDistrictWithDivision(request, rowNum);
            if (existingDistrictId != null && existingDistrictId == Long.MIN_VALUE) {
                return null;
            }
            if (existingDistrictId != null) {
                markMatched(stats);
                return existingDistrictId;
            }
            return createDistrictWithDivision(request, stats, rowNum);
        }
    }

    /**
     * Community: match on numeric district code (FHIR {@code partition_id}) only.
     * Name-only hits with a different stored code are skipped — never {@code setCode}
     * on an existing district (global unique {@code district_code_active_uidx}).
     *
     * @return existing id, {@code Long.MIN_VALUE} to skip the row, or {@code null} to create
     */
    private Long findExistingDistrictWithDivision(HandleDistrictRequest request, int rowNum) {
        String countryKey = request.countryName().toLowerCase();
        String districtKey = request.districtName().toLowerCase();
        Map<String, Map<String, Object>> districts = request.countryDistrict().get(countryKey);
        if (districts == null) {
            return lookupActiveDistrictByNumericCode(request, rowNum);
        }
        if (request.isCommunity()) {
            Long byCode = findDistrictInMapByNumericCode(districts, request, rowNum);
            if (byCode != null) {
                return byCode;
            }
            Long byCodeInDb = lookupActiveDistrictByNumericCode(request, rowNum);
            if (byCodeInDb != null) {
                return byCodeInDb;
            }
            if (hasDistrictNameMatchWithDifferentCode(districts, districtKey, request.districtCode(), rowNum)) {
                return Long.MIN_VALUE;
            }
            return null;
        }
        for (Map.Entry<String, Map<String, Object>> entry : districts.entrySet()) {
            if (!entry.getKey().equalsIgnoreCase(districtKey)) {
                continue;
            }
            Map<String, Object> info = entry.getValue();
            if (info == null) {
                continue;
            }
            return attachDivisionIfMissing(request, (Long) info.get(FieldConstants.ID));
        }
        return null;
    }

    private Long findDistrictInMapByNumericCode(Map<String, Map<String, Object>> districts,
            HandleDistrictRequest request, int rowNum) {
        if (StringUtils.isBlank(request.districtCode())) {
            return null;
        }
        for (Map.Entry<String, Map<String, Object>> entry : districts.entrySet()) {
            Map<String, Object> info = entry.getValue();
            if (info == null) {
                continue;
            }
            if (!sameDistrictCode(String.valueOf(info.get(FieldConstants.CODE)), request.districtCode())) {
                continue;
            }
            if (nameConflictsOnCodeMatch(entry.getKey(), request.districtName(), rowNum,
                    "district", request.districtCode())) {
                return Long.MIN_VALUE;
            }
            Long attached = attachDivisionIfMissing(request, (Long) info.get(FieldConstants.ID));
            if (attached != null) {
                return attached;
            }
        }
        return null;
    }

    private Long lookupActiveDistrictByNumericCode(HandleDistrictRequest request, int rowNum) {
        if (!request.isCommunity() || StringUtils.isBlank(request.districtCode())) {
            return null;
        }
        District byCode = districtRepository.findByNumericCodeAndIsDeletedFalse(request.districtCode());
        if (byCode == null || byCode.isDeleted()) {
            return null;
        }
        if (nameConflictsOnCodeMatch(byCode.getName(), request.districtName(), rowNum,
                "district", request.districtCode())) {
            return Long.MIN_VALUE;
        }
        if (isBlankStoredValue(byCode.getName()) && StringUtils.isNotBlank(request.districtName())) {
            byCode.setName(request.districtName());
            districtRepository.save(byCode);
        }
        return attachDivisionIfMissing(request, byCode.getId());
    }

    /**
     * Updates {@code division_id} when the stored district has none. Does not change
     * {@code code} — that value is the FHIR partition id.
     */
    private Long attachDivisionIfMissing(HandleDistrictRequest request, Long districtId) {
        if (districtId == null) {
            return null;
        }
        District district = districtRepository.findById(districtId).orElse(null);
        if (district == null || district.isDeleted()) {
            return null;
        }
        if (district.getDivisionId() == null && request.divisionId() != null) {
            district.setDivisionId(request.divisionId());
            districtRepository.save(district);
        }
        return districtId;
    }

    private boolean hasDistrictNameMatchWithDifferentCode(Map<String, Map<String, Object>> districts,
            String districtKey, String requestCode, int rowNum) {
        for (Map.Entry<String, Map<String, Object>> entry : districts.entrySet()) {
            if (!entry.getKey().equalsIgnoreCase(districtKey)) {
                continue;
            }
            Map<String, Object> info = entry.getValue();
            String existingCode = info == null ? "" : String.valueOf(info.get(FieldConstants.CODE));
            if (sameDistrictCode(existingCode, requestCode)) {
                continue;
            }
            recordIssue(rowNum, "district code '" + requestCode
                    + "' conflicts with stored code '" + existingCode + "' for " + districtKey);
            return true;
        }
        return false;
    }

    private Long createDistrictWithDivision(HandleDistrictRequest request, UploadStats stats, int rowNum) {
        if (request.isCommunity() && StringUtils.isNotBlank(request.districtCode())) {
            District existing = districtRepository.findByNumericCodeAndIsDeletedFalse(request.districtCode());
            if (existing != null) {
                if (nameConflictsOnCodeMatch(existing.getName(), request.districtName(), rowNum,
                        "district", request.districtCode())) {
                    return null;
                }
                if (isBlankStoredValue(existing.getName()) && StringUtils.isNotBlank(request.districtName())) {
                    existing.setName(request.districtName());
                    districtRepository.save(existing);
                }
                if (existing.getDivisionId() == null && request.divisionId() != null) {
                    existing.setDivisionId(request.divisionId());
                    districtRepository.save(existing);
                }
                registerCreatedDistrictInMaps(request, existing.getId(),
                        resolveDistrictParentTenantId(request, request.countryName().toLowerCase()));
                markMatched(stats);
                return existing.getId();
            }
        }
        String countryKey = request.countryName().toLowerCase();
        String districtKey = request.districtName().toLowerCase();
        Long parentTenantId = resolveDistrictParentTenantId(request, countryKey);
        Organization org = createTenant(AdminConstants.KEY_DISTRICT_NAME, parentTenantId, request.districtName());
        District district = request.isCommunity()
                ? new District(request.districtName(), request.districtCode(), request.countryId(),
                        request.divisionId(), org.getId())
                : new District(request.districtName(), request.countryId(), request.divisionId(), org.getId());
        district = saveNewDistrictCatchingCodeConflict(district, request.districtCode(), request.districtName());
        if (district == null) {
            District raced = StringUtils.isNotBlank(request.districtCode())
                    ? districtRepository.findByNumericCodeAndIsDeletedFalse(request.districtCode()) : null;
            if (raced != null) {
                if (nameConflictsOnCodeMatch(raced.getName(), request.districtName(), rowNum,
                        "district", request.districtCode())) {
                    discardOrphanOrganization(org);
                    return null;
                }
                reuseExistingTenant(org, raced.getId(), raced.getTenantId());
                markMatched(stats);
                return raced.getId();
            }
            discardOrphanOrganization(org);
            recordIssue(rowNum, "district code '" + request.districtCode() + "' already exists");
            return null;
        }
        updateOrganization(org, district.getId());
        registerCreatedDistrictInMaps(request, district.getId(), parentTenantId);
        markCreated(stats);
        return district.getId();
    }

    private void registerCreatedDistrictInMaps(HandleDistrictRequest request, Long districtId, Long parentTenantId) {
        String countryKey = request.countryName().toLowerCase();
        String districtKey = request.districtName().toLowerCase();
        Map<String, Map<String, Object>> inner = request.countryDistrict().computeIfAbsent(countryKey, k -> new ConcurrentHashMap<>());
        updateMap(inner, districtKey, districtId, normalizeRegionCode(request.districtCode()), parentTenantId);
        Map<String, Object> districtInfo = inner.get(districtKey);
        if (districtInfo != null) {
            districtInfo.put(AdminConstants.KEY_DIVISION_ID, request.divisionId());
        }
    }

    /**
     * Inserts a district; on concurrent duplicate of {@code district_code_active_uidx} (source of
     * truth, {@code CAST(code AS bigint)}) or {@code district_code_division_active_uidx}
     * (narrative {@code (code, parent)} — largely redundant; same code in two divisions is
     * already illegal), returns null so the caller can match-and-reuse.
     * Postgres may report either index name. Unique races must not become INVALID_FILE (10003).
     * <p>
     * Requires user-service Flyway {@code V2026_08_18_001} in the same release window as
     * spice-service {@code feature/uhis-1875} (inventory → this Flyway → spice-service jar).
     * Upsert without indexes still allows duplicate inserts; indexes without this catch
     * bubble unique violations to admin as raw DB / INVALID_FILE (10003).
     * </p>
     */
    private District saveNewDistrictCatchingCodeConflict(District district, String code, String name) {
        try {
            return districtRepository.save(district);
        } catch (DataIntegrityViolationException ex) {
            if (isDistrictCodeUniqueIndexViolation(ex)) {
                Logger.logWarn("Skipping district creation: code '" + code
                        + "' conflicted under concurrency / unique index (" + name + ")");
                return null;
            }
            throw ex;
        }
    }

    private Long saveNewChiefdomCatchingCodeConflict(Chiefdom chiefdom, String code, Long districtId) {
        try {
            return chiefdomRepository.save(chiefdom).getId();
        } catch (DataIntegrityViolationException ex) {
            if (isUniqueIndexViolation(ex, IDX_CHIEFDOM_CODE_DISTRICT)) {
                return null;
            }
            throw ex;
        }
    }

    private Division saveNewDivisionCatchingCodeConflict(Division division, String code) {
        try {
            return divisionRepository.save(division);
        } catch (DataIntegrityViolationException ex) {
            if (isUniqueIndexViolation(ex, IDX_DIVISION_CODE_COUNTRY)) {
                Logger.logWarn("Skipping division creation: code '" + code
                        + "' conflicted under concurrency / unique index");
                return null;
            }
            throw ex;
        }
    }

    private static void markMatched(UploadStats stats) {
        if (stats != null) {
            stats.matched();
        }
    }

    private static void markCreated(UploadStats stats) {
        if (stats != null) {
            stats.created();
        }
    }

    private static void recordIssue(int rowNum, String message) {
        Logger.logWarn(rowNum >= 0 ? "Row " + rowNum + ": " + message : message);
    }

    private static boolean isBlankStoredValue(String value) {
        return StringUtils.isBlank(value) || Constants.EMPTY.equals(value) || "null".equalsIgnoreCase(value);
    }

    /**
     * {@code (code, parent)} is identity. A non-blank stored name that disagrees with the sheet
     * is a conflict (same rule as {@link UploadStats#claimParentCode}).
     *
     * @return true when the row should be skipped
     */
    private boolean nameConflictsOnCodeMatch(String storedName, String sheetName, int rowNum,
            String entityLabel, String code) {
        if (isBlankStoredValue(storedName) || storedName.equalsIgnoreCase(sheetName)) {
            return false;
        }
        recordIssue(rowNum, entityLabel + " code '" + code + "' already exists as '" + storedName + "'");
        return true;
    }

    private static boolean isUniqueIndexViolation(DataIntegrityViolationException ex, String indexName) {
        Throwable cause = ex.getMostSpecificCause();
        String message = cause != null ? String.valueOf(cause.getMessage()) : String.valueOf(ex.getMessage());
        return message != null && message.contains(indexName);
    }

    /**
     * Postgres may report {@code district_code_active_uidx} (source of truth) or
     * {@code district_code_division_active_uidx} (narrative {@code (code, parent)}). Catch both.
     */
    private static boolean isDistrictCodeUniqueIndexViolation(DataIntegrityViolationException ex) {
        return isUniqueIndexViolation(ex, IDX_DISTRICT_CODE_GLOBAL)
                || isUniqueIndexViolation(ex, IDX_DISTRICT_CODE_DIVISION);
    }

    private Long resolveDistrictParentTenantId(HandleDistrictRequest request, String countryKey) {
        Long parentTenantId = null;
        if (request.divisionName() != null && request.countryDivision() != null) {
            Map<String, Map<String, Object>> divs = request.countryDivision().get(countryKey);
            if (divs != null) {
                Map<String, Object> divInfo = divs.get(request.divisionName().toLowerCase());
                if (divInfo != null && divInfo.get(AdminConstants.KEY_DIVISION_TENANT_ID) != null) {
                    parentTenantId = Long.valueOf(String.valueOf(divInfo.get(AdminConstants.KEY_DIVISION_TENANT_ID)));
                }
            }
        }
        if (parentTenantId == null) {
            Country country = countryRepository.findByIdAndIsDeletedFalseAndIsActiveTrue(request.countryId());
            parentTenantId = country != null ? country.getTenantId() : null;
        }
        return parentTenantId != null ? parentTenantId : request.countryId();
    }

    /**
     * Handles the processing of a chiefdom entity by validating and saving it to the repository.
     * <p>
     * This method is a wrapper around the generic handleRegion method, specifically for chiefdom processing.
     * It ensures that the chiefdom data is unique within the specified district and maintains the proper
     * hierarchical relationship between district and chiefdom.
     * </p>
     *
     * @param districtName The name of the district to which the chiefdom belongs
     * @param chiefdomName The name of the chiefdom to be processed
     * @param chiefdomCode The code of the chiefdom to be processed
     * @param districtId The ID of the district to which the chiefdom belongs
     * @param districtChiefdom A map containing existing chiefdoms organized by district
     * @param isCommunity A flag indicating whether the operation is for a community-based application
     * @param countryId The ID of the country to which the chiefdom belongs
     * @return The ID of the processed or newly created chiefdom, or null if a duplicate was found
     */
    private Long handleChiefdom(String districtName, String chiefdomName, String chiefdomCode, Long districtId,
                              Map<String, Map<String, Map<String, Object>>> districtChiefdom, boolean isCommunity,
                              Long countryId, UploadStats stats, int rowNum) {
        if (isCommunity && StringUtils.isNotBlank(chiefdomCode) && stats != null
                && !stats.claimParentCode("chiefdom|" + districtId + "|" + chiefdomCode, chiefdomName)) {
            recordIssue(rowNum, "duplicate chiefdom code '" + chiefdomCode
                    + "' under the same district with a different name");
            return null;
        }
        return handleRegion(AdminConstants.KEY_CHIEFDOM_NAME, districtName, chiefdomName, chiefdomCode, districtId,
                districtChiefdom, isCommunity, countryId, stats, rowNum);
    }

    /**
     * Resolves or creates a Division for the given country. Used during region upload when Division columns are present.
     * Community identity is {@code (countryId, code)}; unique index {@code division_code_country_active_uidx}
     * is the concurrent-upload backstop.
     *
     * @param countryName    the country name (for map lookup)
     * @param divisionName  the division name
     * @param divisionCode  the division code (may be blank)
     * @param countryId     the country id
     * @param countryDivision map country name -> division name -> division info (id, code, parentTenantId, divisionTenantId)
     * @param isCommunity   whether community hierarchy is used
     * @return the division id, or null if divisionName is blank
     */
    private Long handleDivision(String countryName, String divisionName, String divisionCode, Long countryId,
                               Map<String, Map<String, Map<String, Object>>> countryDivision, boolean isCommunity,
                               UploadStats stats, int rowNum) {
        if (StringUtils.isBlank(divisionName)) {
            return null;
        }
        String countryKey = countryName.toLowerCase();
        String divisionKey = divisionName.toLowerCase();
        Map<String, Map<String, Object>> divisions = countryDivision.computeIfAbsent(countryKey, k -> new ConcurrentHashMap<>());
        // Serialize division resolve/create per country to preserve existing uniqueness rules.
        synchronized (divisions) {
            Long existingId = findExistingDivisionInMap(countryKey, divisionKey, divisionCode, countryDivision,
                    isCommunity, rowNum);
            if (existingId != null) {
                if (existingId == Long.MIN_VALUE) {
                    return null;
                }
                markMatched(stats);
                return existingId;
            }
            if (isCommunity && StringUtils.isNotBlank(divisionCode)) {
                Division byCode = divisionRepository.findByCountryIdAndCodeAndIsDeletedFalseAndIsActiveTrue(
                        countryId, normalizeRegionCode(divisionCode));
                if (byCode != null) {
                    if (nameConflictsOnCodeMatch(byCode.getName(), divisionName, rowNum, "division", divisionCode)) {
                        return null;
                    }
                    if (isBlankStoredValue(byCode.getName()) && StringUtils.isNotBlank(divisionName)) {
                        byCode.setName(divisionName);
                        byCode = divisionRepository.save(byCode);
                    }
                    markMatched(stats);
                    String mapKey = !isBlankStoredValue(byCode.getName()) ? byCode.getName().toLowerCase() : divisionKey;
                    return registerExistingDivisionFromDb(byCode, countryKey, mapKey,
                            normalizeRegionCode(byCode.getCode()), countryId, countryDivision);
                }
            }
            Division existing = divisionRepository.findByCountryIdAndNameIgnoreCaseAndIsDeletedFalseAndIsActiveTrue(countryId, divisionName);
            if (existing != null) {
                if (isCommunity && StringUtils.isNotBlank(divisionCode)
                        && !isBlankStoredValue(existing.getCode())
                        && !existing.getCode().equals(normalizeRegionCode(divisionCode))) {
                    recordIssue(rowNum, "division code '" + divisionCode
                            + "' conflicts with stored code '" + existing.getCode() + "' for " + divisionName);
                    return null;
                }
                if (isCommunity && StringUtils.isNotBlank(divisionCode) && isBlankStoredValue(existing.getCode())) {
                    existing.setCode(normalizeRegionCode(divisionCode));
                    existing = divisionRepository.save(existing);
                }
                markMatched(stats);
                return registerExistingDivisionFromDb(existing, countryKey, divisionKey,
                        normalizeRegionCode(existing.getCode()), countryId, countryDivision);
            }
            Long createdId = createAndRegisterDivision(countryKey, divisionKey, divisionName, divisionCode, countryId, countryDivision, isCommunity);
            if (createdId == null) {
                Division raced = StringUtils.isNotBlank(divisionCode)
                        ? divisionRepository.findByCountryIdAndCodeAndIsDeletedFalseAndIsActiveTrue(
                                countryId, normalizeRegionCode(divisionCode)) : null;
                if (raced != null) {
                    if (nameConflictsOnCodeMatch(raced.getName(), divisionName, rowNum, "division", divisionCode)) {
                        return null;
                    }
                    markMatched(stats);
                    String mapKey = !isBlankStoredValue(raced.getName()) ? raced.getName().toLowerCase() : divisionKey;
                    return registerExistingDivisionFromDb(raced, countryKey, mapKey,
                            normalizeRegionCode(raced.getCode()), countryId, countryDivision);
                }
                recordIssue(rowNum, "division code '" + divisionCode + "' already exists");
                return null;
            }
            markCreated(stats);
            return createdId;
        }
    }

    private Long findExistingDivisionInMap(String countryKey, String divisionKey, String divisionCode,
            Map<String, Map<String, Map<String, Object>>> countryDivision, boolean isCommunity, int rowNum) {
        Map<String, Map<String, Object>> divisions = countryDivision.get(countryKey);
        if (divisions == null) {
            return null;
        }
        String sheetCode = normalizeRegionCode(divisionCode);
        for (Map.Entry<String, Map<String, Object>> entry : divisions.entrySet()) {
            String existingName = entry.getKey();
            Map<String, Object> info = entry.getValue();
            if (info == null) {
                continue;
            }
            String existingCode = String.valueOf(info.get(FieldConstants.CODE));
            if (!isCommunity) {
                if (existingName.equalsIgnoreCase(divisionKey)) {
                    return (Long) info.get(FieldConstants.ID);
                }
                continue;
            }
            if (StringUtils.isNotBlank(existingCode) && existingCode.equals(sheetCode)) {
                if (nameConflictsOnCodeMatch(existingName, divisionKey, rowNum, "division", divisionCode)) {
                    return Long.MIN_VALUE;
                }
                return (Long) info.get(FieldConstants.ID);
            }
            if (existingName.equalsIgnoreCase(divisionKey)) {
                if (!isBlankStoredValue(existingCode) && StringUtils.isNotBlank(sheetCode)
                        && !existingCode.equals(sheetCode)) {
                    recordIssue(rowNum, "division code '" + divisionCode
                            + "' conflicts with stored code '" + existingCode + "' for " + divisionKey);
                    return Long.MIN_VALUE;
                }
                return (Long) info.get(FieldConstants.ID);
            }
        }
        return null;
    }

    private Long registerExistingDivisionFromDb(Division existing, String countryKey, String divisionKey,
            String divisionCode, Long countryId, Map<String, Map<String, Map<String, Object>>> countryDivision) {
        Long divId = existing.getId();
        Map<String, Object> divisionInfo = new HashMap<>();
        divisionInfo.put(FieldConstants.ID, divId);
        divisionInfo.put(FieldConstants.CODE, normalizeRegionCode(divisionCode));
        Country c = countryRepository.findByIdAndIsDeletedFalseAndIsActiveTrue(countryId);
        divisionInfo.put(AdminConstants.KEY_PARENT_TENANT_ID, c != null ? c.getTenantId() : null);
        if (existing.getTenantId() != null) {
            divisionInfo.put(AdminConstants.KEY_DIVISION_TENANT_ID, existing.getTenantId());
        }
        countryDivision.computeIfAbsent(countryKey, k -> new ConcurrentHashMap<>()).put(divisionKey, divisionInfo);
        return divId;
    }

    private Long createAndRegisterDivision(String countryKey, String divisionKey, String divisionName, String divisionCode,
            Long countryId, Map<String, Map<String, Map<String, Object>>> countryDivision, boolean isCommunity) {
        Long countryTenantId = resolveParentTenantIdForNewRegion(AdminConstants.KEY_DIVISION_NAME, countryId);
        if (countryTenantId == null) {
            Country country = countryRepository.findByIdAndIsDeletedFalseAndIsActiveTrue(countryId);
            countryTenantId = country != null ? country.getTenantId() : null;
        }
        Organization org = createTenant(AdminConstants.FORM_NAME_DIVISION, countryTenantId, divisionName);
        try {
            Division division = isCommunity
                    ? new Division(divisionName, normalizeRegionCode(divisionCode), countryId, org.getId())
                    : new Division(divisionName, countryId, org.getId());
            division = saveNewDivisionCatchingCodeConflict(division, divisionCode);
            if (division == null) {
                discardOrphanOrganization(org);
                return null;
            }
            updateOrganization(org, division.getId());
            Map<String, Object> divisionInfo = new HashMap<>();
            divisionInfo.put(FieldConstants.ID, division.getId());
            divisionInfo.put(FieldConstants.CODE, normalizeRegionCode(divisionCode));
            divisionInfo.put(AdminConstants.KEY_PARENT_TENANT_ID, countryTenantId);
            divisionInfo.put(AdminConstants.KEY_DIVISION_TENANT_ID, org.getId());
            countryDivision.computeIfAbsent(countryKey, k -> new ConcurrentHashMap<>()).put(divisionKey, divisionInfo);
            return division.getId();
        } catch (DataIntegrityViolationException ex) {
            discardOrphanOrganization(org);
            throw ex;
        }
    }

    /**
     * Handles the processing of a village entity by validating and saving it to the repository.
     * <p>
     * This method ensures that the village data is unique within the specified chiefdom and district.
     * It checks for duplicates based on the village name and code, and if no duplicates are found,
     * it saves the village entity to the repository.
     * </p>
     *
     * @param districtName   The name of the district to which the village belongs.
     * @param chiefdomName   The name of the chiefdom to which the village belongs.
     * @param villageName    The name of the village to be processed.
     * @param villageCode    The code of the village to be processed.
     * @param countryId      The ID of the country to which the village belongs.
     * @param districtId     The ID of the district to which the village belongs.
     * @param chiefdomId     The ID of the chiefdom to which the village belongs.
     * @param chiefdomVillage A map containing existing villages organized by chiefdom and district.
     * @param isCommunity    A flag indicating whether the operation is for a community-based application.
     * @return The ID of the village (newly created or existing).
     */
    private Long handleVillage(HandleVillageRequest request) {
        return handleVillage(request, null, -1);
    }

    private Long handleVillage(HandleVillageRequest request, UploadStats stats, int rowNum) {
        String villageCode = request.villageCode() != null ? request.villageCode().trim() : request.villageCode();
        if (request.isCommunity() && StringUtils.isNotBlank(villageCode) && stats != null
                && !stats.claimParentCode("village|" + request.chiefdomId() + "|" + villageCode, request.villageName())) {
            recordIssue(rowNum, "duplicate village code '" + villageCode
                    + "' under the same chiefdom with a different name");
            return null;
        }
        Map<String, Map<String, Object>> villages = request.chiefdomVillage()
                .computeIfAbsent(request.districtName().toLowerCase() + "|" + request.chiefdomName().toLowerCase(),
                        k -> new ConcurrentHashMap<>());
        synchronized (villages) {
            Long existingVillageId = findDuplicateVillage(villages, request, rowNum);
            if (existingVillageId != null) {
                if (existingVillageId == Long.MIN_VALUE) {
                    return null;
                }
                if (!persistVillageCodeIfNeeded(existingVillageId, villageCode, request.villageName(), rowNum)) {
                    return null;
                }
                markMatched(stats);
                return existingVillageId;
            }
            if (request.isCommunity() && StringUtils.isNotBlank(villageCode)) {
                Village byCode = villageRepository.findByCodeAndChiefdomIdAndIsDeletedFalse(villageCode, request.chiefdomId());
                if (byCode != null) {
                    if (nameConflictsOnCodeMatch(byCode.getName(), request.villageName(), rowNum,
                            "village", villageCode)) {
                        return null;
                    }
                    if (isBlankStoredValue(byCode.getName()) && StringUtils.isNotBlank(request.villageName())) {
                        byCode.setName(request.villageName());
                        villageRepository.save(byCode);
                    }
                    String mapName = !isBlankStoredValue(byCode.getName()) ? byCode.getName() : request.villageName();
                    updateMap(villages, mapName.toLowerCase(), byCode.getId(),
                            normalizeRegionCode(byCode.getCode()), request.chiefdomId());
                    markMatched(stats);
                    return byCode.getId();
                }
                Village byName = villageRepository.findByNameIgnoreCaseAndChiefdomIdAndIsDeletedFalse(
                        request.villageName(), request.chiefdomId());
                if (byName != null) {
                    if (StringUtils.isNotBlank(byName.getCode()) && !byName.getCode().equals(villageCode)) {
                        recordIssue(rowNum, "village code '" + villageCode
                                + "' conflicts with stored code '" + byName.getCode() + "' for " + request.villageName());
                        return null;
                    }
                    if (isBlankStoredValue(byName.getCode()) && StringUtils.isNotBlank(villageCode)) {
                        byName.setCode(villageCode);
                        villageRepository.save(byName);
                    }
                    updateMap(villages, byName.getName().toLowerCase(), byName.getId(),
                            normalizeRegionCode(byName.getCode()), request.chiefdomId());
                    markMatched(stats);
                    return byName.getId();
                }
            }
            try {
                Long villageId = villageRepository.save(
                        request.isCommunity()
                                ? new Village(request.villageName(), villageCode, null, request.countryId(),
                                        request.districtId(), request.chiefdomId())
                                : new Village(request.villageName(), request.countryId(), request.districtId(), request.chiefdomId())
                ).getId();
                updateMap(villages, request.villageName().toLowerCase(), villageId, villageCode, request.chiefdomId());
                markCreated(stats);
                return villageId;
            } catch (DataIntegrityViolationException ex) {
                if (isUniqueIndexViolation(ex, IDX_VILLAGE_CODE_CHIEFDOM) && StringUtils.isNotBlank(villageCode)) {
                    Village existing = villageRepository.findByCodeAndChiefdomIdAndIsDeletedFalse(
                            villageCode, request.chiefdomId());
                    if (existing != null) {
                        if (nameConflictsOnCodeMatch(existing.getName(), request.villageName(), rowNum,
                                "village", villageCode)) {
                            return null;
                        }
                        markMatched(stats);
                        return existing.getId();
                    }
                }
                throw ex;
            }
        }
    }

    /**
     * Fills a blank stored village code from the sheet. Name-match with a different
     * non-blank stored code is a conflict — never overwrite.
     *
     * @return false when the row should be skipped
     */
    private boolean persistVillageCodeIfNeeded(Long villageId, String villageCode, String villageName, int rowNum) {
        if (villageId == null || StringUtils.isBlank(villageCode)) {
            return true;
        }
        Village village = villageRepository.findById(villageId).orElse(null);
        if (village == null) {
            return true;
        }
        if (isBlankStoredValue(village.getCode())) {
            village.setCode(villageCode);
            villageRepository.save(village);
            return true;
        }
        if (!village.getCode().equals(villageCode)) {
            recordIssue(rowNum, "village code '" + villageCode
                    + "' conflicts with stored code '" + village.getCode() + "' for " + villageName);
            return false;
        }
        return true;
    }

    private Long findDuplicateVillage(Map<String, Map<String, Object>> villages, HandleVillageRequest request,
            int rowNum) {
        String sheetCode = request.villageCode() != null ? request.villageCode().trim() : request.villageCode();
        for (Map.Entry<String, Map<String, Object>> entry : villages.entrySet()) {
            String existingVillageName = entry.getKey();
            Map<String, Object> villageInfo = entry.getValue();
            if (villageInfo == null) {
                continue;
            }
            String existingVillageCode = String.valueOf(villageInfo.get(FieldConstants.CODE));
            if (!request.isCommunity()) {
                if (existingVillageName.equalsIgnoreCase(request.villageName())) {
                    Logger.logInfo("Skipping row due to duplicate village: " + request.chiefdomName()
                            + " | " + request.villageName());
                    return Long.valueOf(String.valueOf(villageInfo.get(FieldConstants.ID)));
                }
                continue;
            }
            boolean codesMatch = StringUtils.isNotBlank(existingVillageCode) && StringUtils.isNotBlank(sheetCode)
                    && existingVillageCode.equals(sheetCode);
            if (codesMatch) {
                if (nameConflictsOnCodeMatch(existingVillageName, request.villageName(), rowNum,
                        "village", sheetCode)) {
                    return Long.MIN_VALUE;
                }
                Logger.logInfo("Skipping row due to duplicate village: " + request.chiefdomName()
                        + " | " + request.villageName());
                return Long.valueOf(String.valueOf(villageInfo.get(FieldConstants.ID)));
            }
            if (existingVillageName.equalsIgnoreCase(request.villageName())) {
                if (!isBlankStoredValue(existingVillageCode) && StringUtils.isNotBlank(sheetCode)
                        && !existingVillageCode.equals(sheetCode)) {
                    recordIssue(rowNum, "village code '" + sheetCode
                            + "' conflicts with stored code '" + existingVillageCode + "' for "
                            + request.villageName());
                    return Long.MIN_VALUE;
                }
                Logger.logInfo("Skipping row due to duplicate village: " + request.chiefdomName()
                        + " | " + request.villageName());
                return Long.valueOf(String.valueOf(villageInfo.get(FieldConstants.ID)));
            }
        }
        return null;
    }

    /**
     * Upserts a sub-village from an upload row. Codes are never generated: a blank or invalid
     * code skips the row (logged only; not returned in {@link RegionUploadResult}).
     * Workbooks that omit the sub-village code column drop those rows.
     * <ul>
     *     <li>Match on {@code (code, village_id)}; keep the stored name unless it is blank.
     *     A non-blank stored name that disagrees with the sheet is a conflict and is skipped.</li>
     *     <li>Name match fills a blank stored code; a different non-blank stored code is skipped.</li>
     *     <li>Otherwise insert with the spreadsheet code.</li>
     * </ul>
     *
     * @param villageName    The name of the parent village (for logging purposes).
     * @param subVillageName The name of the sub village to be processed.
     * @param subVillageCode The code from the sheet; required. Blank or invalid skips the row.
     * @param villageId      The ID of the parent village.
     * @param countryId      The ID of the country to which the sub village belongs.
     * @param districtId     The ID of the district to which the sub village belongs.
     * @param chiefdomId     The ID of the chiefdom to which the sub village belongs.
     * @param subVillageLocks Per-upload villageId → mutex map (must not be shared across concurrent uploads).
     */
    private void handleSubVillage(String villageName, String subVillageName, String subVillageCode, Long villageId,
                                  Long countryId, Long districtId, Long chiefdomId,
                                  Map<Long, Object> subVillageLocks) {
        handleSubVillage(villageName, subVillageName, subVillageCode, villageId, countryId, districtId, chiefdomId,
                subVillageLocks, null, -1);
    }

    private void handleSubVillage(String villageName, String subVillageName, String subVillageCode, Long villageId,
                                  Long countryId, Long districtId, Long chiefdomId,
                                  Map<Long, Object> subVillageLocks, UploadStats stats, int rowNum) {
        if (StringUtils.isEmpty(subVillageName) || Objects.isNull(villageId)) {
            Logger.logWarn("Skipping sub village creation: subVillageName or villageId is empty/null");
            return;
        }
        String trimmedCode = StringUtils.isNotBlank(subVillageCode) ? subVillageCode.trim() : null;
        if (StringUtils.isBlank(trimmedCode)) {
            recordIssue(rowNum, "blank sub-village code for '" + subVillageName + "' in village " + villageName);
            Logger.logWarn("Skipping sub village: blank code for " + subVillageName);
            return;
        }
        if (!subVillageService.isValidSubVillageCode(trimmedCode)) {
            recordIssue(rowNum, "invalid sub-village code '" + trimmedCode + "' for '" + subVillageName + "'");
            Logger.logWarn("Skipping sub village: invalid code " + trimmedCode);
            return;
        }
        if (stats != null && !stats.claimParentCode("subVillage|" + villageId + "|" + trimmedCode, subVillageName)) {
            recordIssue(rowNum, "duplicate sub-village code '" + trimmedCode
                    + "' under village '" + villageName + "' with a different name");
            return;
        }

        Object lock = subVillageLocks.computeIfAbsent(villageId, id -> new Object());
        synchronized (lock) {
            SubVillage byCode = subVillageRepository.findByCodeAndVillageIdAndIsDeletedFalse(trimmedCode, villageId);
            if (byCode != null) {
                if (nameConflictsOnCodeMatch(byCode.getName(), subVillageName, rowNum, "sub village", trimmedCode)) {
                    return;
                }
                if (isBlankStoredValue(byCode.getName()) && StringUtils.isNotBlank(subVillageName)) {
                    byCode.setName(subVillageName);
                    subVillageRepository.save(byCode);
                }
                markMatched(stats);
                return;
            }
            SubVillage byName = subVillageRepository.findByNameIgnoreCaseAndVillageIdAndIsDeletedFalse(
                    subVillageName.strip(), villageId);
            if (byName != null) {
                if (StringUtils.isNotBlank(byName.getCode()) && !byName.getCode().equals(trimmedCode)) {
                    recordIssue(rowNum, "sub-village code '" + trimmedCode
                            + "' conflicts with stored code '" + byName.getCode() + "' for " + subVillageName);
                    return;
                }
                if (isBlankStoredValue(byName.getCode())) {
                    byName.setCode(trimmedCode);
                    subVillageRepository.save(byName);
                }
                markMatched(stats);
                return;
            }
            if (subVillageService.isCodeExists(trimmedCode, villageId)) {
                markMatched(stats);
                return;
            }
            try {
                SubVillage subVillage = new SubVillage(subVillageName, trimmedCode, null, villageId, countryId,
                        districtId, chiefdomId);
                subVillage.setActive(true);
                subVillage.setDeleted(false);
                subVillageRepository.save(subVillage);
                markCreated(stats);
                Logger.logInfo("Created sub village: " + subVillageName + " with code: " + trimmedCode
                        + " for village: " + villageName);
            } catch (DataIntegrityViolationException ex) {
                if (isUniqueIndexViolation(ex, IDX_SUB_VILLAGE_CODE_VILLAGE)) {
                    markMatched(stats);
                    return;
                }
                throw ex;
            }
        }
    }

    /**
     * Retrieves the parent tenant ID (organization id) from the provided region map or falls back to the default ID.
     * <p>
     * The entity map is keyed by region name; each value is a map containing id, code, and parentTenantId.
     * This method reads parentTenantId from any existing region entry (siblings share the same parent).
     * </p>
     *
     * @param entityMap A map of region name to metadata (id, code, parentTenantId).
     * @param defaultId The fallback ID to return if no parent tenant ID is found in the map.
     * @return The parent tenant ID from the map or the default ID if not found.
     */
    private Long getParentTenantId(Map<String, Map<String, Object>> entityMap, Long defaultId) {
        for (Map<String, Object> regionInfo : entityMap.values()) {
            if (regionInfo == null) {
                continue;
            }
            Object parentTenantId = regionInfo.get(AdminConstants.KEY_PARENT_TENANT_ID);
            if (parentTenantId instanceof Long id) {
                return id;
            }
        }
        return defaultId;
    }

    /**
     * Resolves the parent's organization (tenant) ID when creating a new region and the metadata map
     * has no existing siblings (e.g. first district in country, first chiefdom in district).
     * Uses the parent entity's tenant_id so that parent_organization_id in the organization table
     * correctly points to the parent organization row.
     *
     * @param regionType The type of region being created (district or chiefdom).
     * @param parentId   The parent entity's table id (country.id for district, district.id for chiefdom).
     * @return The parent's tenant/organization id, or null if not found.
     */
    private Long resolveParentTenantIdForNewRegion(String regionType, Long parentId) {
        if (parentId == null) {
            return null;
        }
        if (AdminConstants.KEY_DISTRICT_NAME.equals(regionType)) {
            Country country = countryRepository.findByIdAndIsDeletedFalseAndIsActiveTrue(parentId);
            return country != null ? country.getTenantId() : null;
        }
        if (AdminConstants.KEY_CHIEFDOM_NAME.equals(regionType)) {
            return districtRepository.findById(parentId)
                    .filter(d -> !d.isDeleted())
                    .map(District::getTenantId)
                    .orElse(null);
        }
        if (AdminConstants.KEY_DIVISION_NAME.equals(regionType)) {
            Country country = countryRepository.findByIdAndIsDeletedFalseAndIsActiveTrue(parentId);
            return country != null ? country.getTenantId() : null;
        }
        return null;
    }
    /**
     * Safely strips leading and trailing whitespace from a string.
     * <p>
     * If the input value is null, it returns an empty string to avoid null pointer exceptions.
     * </p>
     *
     * @param value The string to be stripped of whitespace.
     * @return A trimmed string or an empty string if the input is null.
     */
    private String safeStrip(String value) {
        return Objects.isNull(value) ? "" : value.strip();
    }

    /** Regex for valid country/region code (e.g. 2–3 uppercase letters). Override via {@code country.region-code.pattern}. */
    @Value("${country.region-code.pattern:^[A-Z]{2,3}$}")
    private String countryCodePattern;

    /**
     * Updates region code in country table from uploaded excel country code.
     * The update runs only when current region_code is null/blank.
     * Country code is normalized (trim + uppercase) before validation and persistence.
     */
    private void updateCountryRegionCodeFromUpload(Long countryId, String countryName, String countryCode, int rowNum) {
        if (StringUtils.isBlank(countryCode)) {
            Logger.logWarn("Country code is blank in upload row " + rowNum + " for country: " + countryName);
            return;
        }
        countryCode = countryCode.trim().toUpperCase();
        if (!isValidCountryCodeFormat(countryCode)) {
            Logger.logWarn("Invalid country code format in upload row " + rowNum + " for country: " + countryName
                    + ", code: " + countryCode);
            return;
        }
        String existingRegionCode = countryRepository.getRegionCodeByCountryId(countryId);
        if (StringUtils.isBlank(existingRegionCode)) {
            int updatedRows = countryRepository.updateRegionCodeIfBlank(countryId, countryCode);
            if (updatedRows > 0) {
                Logger.logInfo("Updated country region_code from upload for countryId: " + countryId + ", code: " + countryCode);
            } else {
                Logger.logWarn("Unable to update country region_code from upload for countryId: " + countryId);
            }
            return;
        }
        if (StringUtils.isNotBlank(existingRegionCode) && !StringUtils.equalsIgnoreCase(existingRegionCode, countryCode)) {
            Logger.logWarn("Upload country code mismatch for countryId: " + countryId + ". Existing region_code: "
                    + existingRegionCode + ", uploaded: " + countryCode);
        }
    }

    /**
     * Validates community upload codes for chiefdom, village, and district.
     * <p>
     * District code rules must stay together (do not drop either when editing):
     * <ul>
     *   <li><strong>Length</strong> — {@code isValidLength(districtCode, FOUR)} (≤ 4 chars), so the
     *       value fits a safe {@code int} partition_id range; codes longer than 4 digits fail here
     *       before the numeric check matters.</li>
     *   <li><strong>Numeric form</strong> — {@link #isValidDistrictCode(String)}:
     *       {@code ^[1-9][0-9]*$} (no leading zeros). Zero-pad BBS-style codes that still fit in
     *       4 digits after dropping leading zeros are accepted only in canonical form (e.g.
     *       {@code 52}, not {@code 033}).</li>
     * </ul>
     * </p>
     *
     * @param chiefdomCode The code representing the chiefdom.
     * @param villageCode The code representing the village.
     * @param districtCode The code representing the district.
     */
    private boolean isValidCode(String chiefdomCode, String villageCode, String districtCode) {
        return isValidLength(chiefdomCode, AdminConstants.THREE)
                && villageCode != null && isValidLength(villageCode, AdminConstants.TEN)
                && isValidLength(districtCode, AdminConstants.FOUR)
                && isValidFormat(villageCode)
                && isValidFormat(chiefdomCode)
                && isValidDistrictCode(districtCode);
    }

    /**
     * District code numeric/format rule only ({@code ^[1-9][0-9]*$}). Callers must also enforce
     * {@code isValidLength(districtCode, FOUR)} — see {@link #isValidCode}; both length and
     * numeric checks are required for FHIR partition_id safety (UHIS-1882).
     * <p>
     * Cast to int derives partition_id; leading zeros (e.g. {@code 033} vs {@code 33}) would
     * collide on the same id. Keep in sync with user-service {@code district_code_numeric_chk}
     * ({@code ^[1-9][0-9]*$} and {@code char_length BETWEEN 1 AND 4} on
     * {@code V2026_08_07_001__ADD_DISTRICT_CODE_CONSTRAINTS} / feature/uhis-1892).
     * Deploy that migration with or before this spice-service change (paired release);
     * app-only merge leaves bypass paths under-protected.
     * </p>
     *
     * @param districtCode The code representing the district.
     */
    private boolean isValidDistrictCode(String districtCode) {
        return StringUtils.isNotBlank(districtCode) && districtCode.matches("^[1-9][0-9]*$");
    }

    /**
     * True when two district codes denote the same FHIR partition_id (numeric equality),
     * so legacy padded values like {@code 033} match canonical {@code 33}.
     */
    private static boolean sameDistrictCode(String left, String right) {
        String a = normalizeRegionCode(left);
        String b = normalizeRegionCode(right);
        if (a.equals(b)) {
            return true;
        }
        if (a.isEmpty() || b.isEmpty()) {
            return false;
        }
        try {
            return a.chars().allMatch(Character::isDigit)
                    && b.chars().allMatch(Character::isDigit)
                    && Long.parseLong(a) == Long.parseLong(b);
        } catch (NumberFormatException ex) {
            return false;
        }
    }

    /**
     * <p>
     * This method is used to validate the name.
     * </p>
     *
     * @param chiefdomName The name representing the chiefdom.
     * @param villageName The name representing the village.
     * @param districtName The name representing the district.
     */
    private boolean isValidName(String chiefdomName, String villageName, String districtName) {
        return isValidFormat(villageName)
                && isValidFormat(chiefdomName)
                && isValidFormat(districtName);
    }

    /** Default pattern when {@link #countryCodePattern} is not set (e.g. in unit tests). */
    private static final String DEFAULT_COUNTRY_CODE_PATTERN = "^[A-Z]{2,3}$";

    /**
     * Validates country/region code format using configurable pattern (default 2–3 uppercase letters).
     *
     * @param code The country or region code from upload (should be normalized: trimmed and uppercased).
     * @return true if format matches {@link #countryCodePattern} or default pattern.
     */
    private boolean isValidCountryCodeFormat(String code) {
        String pattern = countryCodePattern != null ? countryCodePattern : DEFAULT_COUNTRY_CODE_PATTERN;
        return code != null && code.matches(pattern);
    }

    /**
     * <p>
     * This method is used to validate the given text format.
     * </p>
     *
     * @param text The text representing the input.
     */
    private boolean isValidFormat(String text) {
        return text != null
                && Pattern.compile(Constants.VALID_CODE_AND_NAME_PATTERN).matcher(text).matches();
    }

    /**
     * <p>
     *     Helper method to check if a code is not empty and within a certain length
     * </p>
     *
     * @param code      - Code to check.
     * @param maxLength - Maximum length of code
     * @return          - Returns the boolean value of validation
     */
    private boolean isValidLength(String code, int maxLength) {
        return !code.isEmpty() && code.length() <= maxLength;
    }

    /**
     * Creates a organization.
     *
     * @param formName       The form name associated with the organization.
     * @param parantTenantId The ID of the parent tenant for the organization.
     * @param name           The name of the organization.
     * @return Organization  The saved organization entity.
     */
    private Organization createTenant(String formName, Long parantTenantId, String name) {
        Organization organization = new Organization(formName, name, parantTenantId);
        organization = organizationRepository.save(organization);
        return organization;
    }

    /**
     * Updates the organization's form data ID and persists the changes.
     * <p>
     * This method sets the provided form data ID to the specified organization entity and saves the updated entity
     * to the repository. It is primarily used to link an organization with a specific form data, such as a district,
     * chiefdom, or village, by updating the organization's form data ID to the ID of the newly created or updated entity.
     * </p>
     *
     * @param organization The organization entity to be updated.
     * @param formDataId   The ID of the form data to be associated with the organization.
     * @return The updated organization entity after saving it to the repository.
     */
    private Organization updateOrganization(Organization organization, Long formDataId) {
        organization.setFormDataId(formDataId);
        return organizationRepository.save(organization);
    }

    /**
     * Updates the specified map by associating the given name with the specified ID.
     * <p>
     * This method is used to update a map that holds a collection of names and their corresponding IDs.
     * It inserts a new entry into the map or updates the existing entry for the given name with the new ID.
     * </p>
     *
     * @param map     The map to be updated.
     * @param name    The name to be added or updated in the map.
     * @param id      The ID to be associated with the given name.
     * @param code    The code to be associated with the given name.
     * @param parentTenantId The parentTenantId to be associated with the given name.
     */
    private void updateMap(Map<String, Map<String, Object>> map,
                           String name, Long id, String code, Long parentTenantId) {
        Map<String, Object> valueMap = new HashMap<>();
        valueMap.put(Constants.ID, id);
        valueMap.put(FieldConstants.CODE, code);
        valueMap.put(AdminConstants.KEY_PARENT_TENANT_ID, parentTenantId);
        map.put(name, valueMap);
    }

    /**
     * Creates or updates a nested map structure for hierarchical data organization.
     *
     *
     *@param dataMap         A map containing hierarchical data to be updated or created.
     * @param parentName      The name of the parent entity in the hierarchy.
     * @param childName       The name of the child entity to be added or updated.
     * @param id              The unique identifier of the child entity.
     * @param code            The code associated with the child entity.
     * @param parentTenantId  The tenant ID of the parent entity.
     */
    private void createMap(Map<String, Map<String, Map<String, Object>>> dataMap,
                           String parentName, String childName, Long id, String code, Long parentTenantId) {
        dataMap.computeIfAbsent(parentName, k -> new ConcurrentHashMap<>());
        updateMap(dataMap.get(parentName), childName, id, code, parentTenantId);
    }

    /**
     * Validates sheet headers and returns header labels when display values are used (so callers can read rows by those column names).
     * When countryId is provided and the country has display values, validates against those and returns a map of logical key -> sheet header (lowercase).
     * Otherwise validates against fixed header names and returns null.
     */
    private Map<String, String> validateSheetHeadersAndGetHeaderLabels(XSSFSheet sheet, Long countryId, boolean isCommunity, DataFormatter formatter) {
        Map<String, Object> displayValues = Objects.nonNull(countryId) ? getDisplayValuesForCountry(countryId) : Map.of();
        boolean useDisplayValues = !displayValues.isEmpty()
                && validateHeadersAgainstDisplayValuesWithMap(sheet, displayValues, isCommunity, formatter);

        if (useDisplayValues) {
            return buildHeaderLabelsFromDisplayValues(displayValues, isCommunity);
        }
        validateFixedSheetHeaders(sheet, isCommunity);
        return Map.of();
    }

    private void validateFixedSheetHeaders(XSSFSheet sheet, boolean isCommunity) {
        if (isCommunity) {
            Set<String> requiredHeaders = Set.of(
                    AdminConstants.COUNTRY, AdminConstants.COUNTRY_CODE, AdminConstants.DISTRICT, AdminConstants.DISTRICT_CODE,
                    AdminConstants.CHIEFDOM, AdminConstants.CHIEFDOM_CODE, AdminConstants.VILLAGE, AdminConstants.VILLAGE_CODE,
                    AdminConstants.SUB_VILLAGE
            );
            validateHeaders(sheet, requiredHeaders, AdminConstants.TEN);
        } else {
            Set<String> requiredHeaders = Set.of(
                    AdminConstants.COUNTRY, AdminConstants.COUNTY, AdminConstants.SUB_COUNTY, AdminConstants.VILLAGE
            );
            validateHeaders(sheet, requiredHeaders, AdminConstants.FOUR);
        }
    }

    /**
     * Validates that all required display-value "s" labels are present in the sheet headers. Throws if invalid.
     */
    @SuppressWarnings("unchecked")
    private boolean validateHeadersAgainstDisplayValuesWithMap(XSSFSheet sheet, Map<String, Object> displayValues,
            boolean isCommunity, DataFormatter formatter) {
        List<String> requiredLabels = collectRequiredDisplayLabels(displayValues, isCommunity);
        if (requiredLabels.isEmpty()) {
            return false;
        }
        Set<String> headersFound = collectSheetHeaderLabels(sheet, formatter);
        assertRequiredLabelsPresent(requiredLabels, headersFound);
        return true;
    }

    @SuppressWarnings("unchecked")
    private List<String> collectRequiredDisplayLabels(Map<String, Object> displayValues, boolean isCommunity) {
        String[] keys = isCommunity ? DISPLAY_VALUE_KEYS_COMMUNITY : DISPLAY_VALUE_KEYS_NON_COMMUNITY;
        List<String> requiredLabels = new ArrayList<>();
        for (String key : keys) {
            Object val = displayValues.get(key);
            if (val instanceof Map<?, ?> displayLabelMap) {
                Object s = displayLabelMap.get(AdminConstants.DISPLAY_KEY_SINGULAR);
                if (s != null && StringUtils.isNotBlank(s.toString())) {
                    requiredLabels.add(s.toString().trim().toLowerCase());
                }
            }
        }
        return requiredLabels;
    }

    private Set<String> collectSheetHeaderLabels(XSSFSheet sheet, DataFormatter formatter) {
        XSSFRow headerRow = sheet.getRow(AdminConstants.ZERO);
        if (headerRow == null) {
            throw new DataNotFoundException(10003, AdminConstants.INVALID_HIERARCHY_MESSAGE);
        }
        Set<String> headersFound = new HashSet<>();
        for (int i = 0; i < headerRow.getLastCellNum(); i++) {
            XSSFCell cell = headerRow.getCell(i);
            if (cell != null) {
                String v = formatter.formatCellValue(cell).trim().toLowerCase();
                if (!v.isEmpty()) {
                    headersFound.add(v);
                }
            }
        }
        return headersFound;
    }

    private void assertRequiredLabelsPresent(List<String> requiredLabels, Set<String> headersFound) {
        for (String label : requiredLabels) {
            if (!headersFound.contains(label)) {
                Logger.logError(AdminConstants.MSG_REQUIRED_COLUMN_NOT_FOUND + label);
                throw new DataNotFoundException(10003, AdminConstants.INVALID_HIERARCHY_MESSAGE);
            }
        }
    }

    /**
     * Builds a map of logical field keys to lowercase sheet header names from display values (for row reading).
     * Uses AdminConstants as fallback when a display label is missing so map values are never null.
     */
    @SuppressWarnings("unchecked")
    private Map<String, String> buildHeaderLabelsFromDisplayValues(Map<String, Object> displayValues, boolean isCommunity) {
        Map<String, String> out = new HashMap<>();
        if (isCommunity) {
            out.put(AdminConstants.KEY_HEADER_COUNTRY, nullTo(getDisplayLabelS(displayValues, AdminConstants.DISPLAY_KEY_REGION), AdminConstants.COUNTRY));
            out.put(AdminConstants.KEY_HEADER_COUNTRY_CODE, nullTo(getDisplayLabelCode(displayValues, AdminConstants.DISPLAY_KEY_REGION), AdminConstants.COUNTRY_CODE));
            out.put(AdminConstants.KEY_HEADER_DIVISION, nullTo(getDisplayLabelS(displayValues, AdminConstants.DISPLAY_KEY_DIVISION), AdminConstants.DIVISION));
            out.put(AdminConstants.KEY_HEADER_DIVISION_CODE, nullTo(getDisplayLabelCode(displayValues, AdminConstants.DISPLAY_KEY_DIVISION), AdminConstants.DIVISION_CODE));
            out.put(AdminConstants.KEY_HEADER_DISTRICT, nullTo(getDisplayLabelS(displayValues, AdminConstants.DISPLAY_KEY_DISTRICT), AdminConstants.DISTRICT));
            out.put(AdminConstants.KEY_HEADER_DISTRICT_CODE, nullTo(getDisplayLabelCode(displayValues, AdminConstants.DISPLAY_KEY_DISTRICT), AdminConstants.DISTRICT_CODE));
            out.put(AdminConstants.KEY_HEADER_CHIEFDOM, nullTo(getDisplayLabelS(displayValues, AdminConstants.DISPLAY_KEY_CHIEFDOM), AdminConstants.CHIEFDOM));
            out.put(AdminConstants.KEY_HEADER_CHIEFDOM_CODE, nullTo(getDisplayLabelCode(displayValues, AdminConstants.DISPLAY_KEY_CHIEFDOM), AdminConstants.CHIEFDOM_CODE));
            out.put(AdminConstants.KEY_HEADER_VILLAGE, nullTo(getDisplayLabelS(displayValues, AdminConstants.DISPLAY_KEY_VILLAGE), AdminConstants.VILLAGE));
            out.put(AdminConstants.KEY_HEADER_VILLAGE_CODE, nullTo(getDisplayLabelCode(displayValues, AdminConstants.DISPLAY_KEY_VILLAGE), AdminConstants.VILLAGE_CODE));
            out.put(AdminConstants.KEY_HEADER_SUB_VILLAGE, nullTo(getDisplayLabelS(displayValues, AdminConstants.DISPLAY_KEY_SUB_VILLAGE), AdminConstants.SUB_VILLAGE));
            out.put(AdminConstants.KEY_HEADER_SUB_VILLAGE_CODE, nullTo(getDisplayLabelCode(displayValues, AdminConstants.DISPLAY_KEY_SUB_VILLAGE), AdminConstants.SUB_VILLAGE_CODE));
        } else {
            out.put(AdminConstants.KEY_HEADER_COUNTRY, nullTo(getDisplayLabelS(displayValues, AdminConstants.DISPLAY_KEY_REGION), AdminConstants.COUNTRY));
            out.put(AdminConstants.KEY_HEADER_COUNTY, nullTo(getDisplayLabelS(displayValues, AdminConstants.DISPLAY_KEY_COUNTY), AdminConstants.COUNTY));
            out.put(AdminConstants.KEY_HEADER_SUB_COUNTY, nullTo(getDisplayLabelS(displayValues, AdminConstants.DISPLAY_KEY_SUB_COUNTY), AdminConstants.SUB_COUNTY));
            out.put(AdminConstants.KEY_HEADER_VILLAGE, nullTo(getDisplayLabelS(displayValues, AdminConstants.DISPLAY_KEY_VILLAGE), AdminConstants.VILLAGE));
        }
        return out;
    }

    private static String nullTo(String value, String fallback) {
        return value != null ? value : fallback;
    }

    private String getDisplayLabelS(Map<String, Object> displayValues, String key) {
        Object val = displayValues.get(key);
        if (!(val instanceof Map)) {
            return null;
        }
        Object s = ((Map<String, Object>) val).get(AdminConstants.DISPLAY_KEY_SINGULAR);
        return s != null && StringUtils.isNotBlank(s.toString()) ? s.toString().trim().toLowerCase() : null;
    }

    private String getDisplayLabelCode(Map<String, Object> displayValues, String key) {
        Object val = displayValues.get(key);
        if (val instanceof Map) {
            Object code = ((Map<String, Object>) val).get(AdminConstants.DISPLAY_KEY_CODE);
            if (code != null && StringUtils.isNotBlank(code.toString())) {
                return code.toString().trim().toLowerCase();
            }
        }
        String s = getDisplayLabelS(displayValues, key);
        return s != null ? s + AdminConstants.HEADER_CODE_SUFFIX : null;
    }

    /**
     * Returns the lowercase header string for the given column index from the header row.
     */
    private String getHeaderFromRowAndColumn(Row headerRow, int columnIndex, DataFormatter formatter) {
        if (headerRow == null) {
            return "";
        }
        Cell cell = headerRow.getCell(columnIndex);
        return cell != null ? formatter.formatCellValue(cell).trim().toLowerCase() : "";
    }

    /**
     * Returns display values for the country, using a cache to avoid repeated getCountryDetails calls on frequent uploads.
     * Cache is bounded and shared across uploads to reduce service calls.
     */
    private Map<String, Object> getDisplayValuesForCountry(Long countryId) {
        Map<String, Object> cached = DISPLAY_VALUES_CACHE.get(countryId);
        if (cached != null) {
            return cached;
        }
        try {
            Map<String, Object> displayValues = fetchDisplayValuesFromCountryService(countryId);
            if (displayValues.isEmpty()) {
                return Map.of();
            }
            if (DISPLAY_VALUES_CACHE.size() >= DISPLAY_VALUES_CACHE_MAX_SIZE) {
                DISPLAY_VALUES_CACHE.clear();
            }
            DISPLAY_VALUES_CACHE.put(countryId, displayValues);
            return displayValues;
        } catch (BadRequestException | DataNotFoundException e) {
            Logger.logError("Country not found or invalid countryId: " + countryId + ". Falling back to fixed header validation.");
            return Map.of();
        } catch (Exception e) {
            Logger.logError("Error fetching display values for countryId: " + countryId, e);
            return Map.of();
        }
    }

    private Map<String, Object> fetchDisplayValuesFromCountryService(Long countryId) {
        SearchRequestDTO request = new SearchRequestDTO();
        request.setId(countryId);
        CountryDTO countryDTO = countryService.getCountryDetails(request);
        if (countryDTO == null) {
            return Map.of();
        }
        Map<String, Object> displayValues = countryDTO.getDisplayValues();
        return displayValues == null || displayValues.isEmpty() ? Map.of() : displayValues;
    }

    /**
     * Calls display value API for the country (with caching) and checks that all "s" field values are present in the sheet headers.
     * E.g. displayValues may be {"region": {"p": "Countries", "s": "Country"}} — we require "Country" (case-insensitive) in headers.
     *
     * @return true if the country has display values and all required labels were found in sheet headers; false if country has no display values (caller should use fixed header validation).
     */
    private boolean validateHeadersAgainstDisplayValues(XSSFSheet sheet, Long countryId, boolean isCommunity, DataFormatter formatter) {
        try {
            return validateDisplayValueHeadersOrFalse(sheet, countryId, isCommunity, formatter);
        } catch (DataNotFoundException e) {
            throw e;
        } catch (Exception e) {
            Logger.logError("Error validating headers against display values for countryId: " + countryId, e);
            return false;
        }
    }

    private boolean validateDisplayValueHeadersOrFalse(XSSFSheet sheet, Long countryId, boolean isCommunity, DataFormatter formatter) {
        Map<String, Object> displayValues = getDisplayValuesForCountry(countryId);
        if (displayValues.isEmpty()) {
            return false;
        }
        List<String> requiredLabels = collectRequiredDisplayLabels(displayValues, isCommunity);
        if (requiredLabels.isEmpty()) {
            return false;
        }
        Set<String> headersFound = collectSheetHeaderLabels(sheet, formatter);
        for (String label : requiredLabels) {
            if (!headersFound.contains(label)) {
                Logger.logError("Invalid hierarchy: required column from display values not found in file: " + label);
                throw new DataNotFoundException(10003, AdminConstants.INVALID_HIERARCHY_MESSAGE);
            }
        }
        return true;
    }

    /**
     * <p>
     * This method is used to validate the headers in sheet and its count.
     * </p>
     *
     * @param sheet The Excel sheet to validate headers in.
     * @param requiredHeaders The set of required header names (case-insensitive). All must be present.
     * @param expectedHeaderCount The expected number of headers (including optional ones).
     * @throws DataNotFoundException throws when the header row is not found or does not match the expected headers.
     */
    private void validateHeaders(XSSFSheet sheet, Set<String> requiredHeaders, int expectedHeaderCount) throws DataNotFoundException {
        XSSFRow headerRow = sheet.getRow(AdminConstants.ZERO);
        if (Objects.isNull(headerRow)) {
            Logger.logError("Header row is null or missing in Excel file");
            throw new DataNotFoundException(10003, AdminConstants.INVALID_HIERARCHY_MESSAGE);
        }
        Set<String> headersFound = new HashSet<>();
        int headerCount = AdminConstants.ZERO;
        DataFormatter formatter = new DataFormatter();
        for (int cellIndex = AdminConstants.ZERO; cellIndex < headerRow.getLastCellNum(); cellIndex++) {
            XSSFCell cell = headerRow.getCell(cellIndex);
            if (Objects.isNull(cell)) {
                continue;
            }
            String cellValue = formatter.formatCellValue(cell).trim().toLowerCase();
            if (!cellValue.isEmpty()) {
                headersFound.add(cellValue);
                headerCount++;
            }
        }

        // Check that all required headers are present
        if (!headersFound.containsAll(requiredHeaders)) {
            Set<String> missingHeaders = new HashSet<>(requiredHeaders);
            missingHeaders.removeAll(headersFound);
            Logger.logError("Invalid headers in Excel file. Missing required headers: " + missingHeaders + ", Found: " + headersFound);
            throw new DataNotFoundException(10003, AdminConstants.INVALID_HIERARCHY_MESSAGE);
        }

        // Check header count: should be at least required headers, at most expectedHeaderCount (if optional headers are included)
        int minExpectedCount = requiredHeaders.size();
        int maxExpectedCount = expectedHeaderCount;
        if (headerCount < minExpectedCount || headerCount > maxExpectedCount) {
            Logger.logError("Invalid header count in Excel file. Expected between " + minExpectedCount + " and " + maxExpectedCount + " headers, Found: " + headerCount);
            throw new DataNotFoundException(10003, AdminConstants.INVALID_HIERARCHY_MESSAGE);
        }
    }

    /**
     * {@inheritDoc}
     */
    public void addVillagesToChiefdom(Chiefdom chiefdom, List<Village> villages) {
        List<Village> existingVillages = villageRepository.getVillages(chiefdom.getCountryId(),
                chiefdom.getDistrictId(), chiefdom.getId(), null, null);
        Map<String, Village> metaVillages = new HashMap<>();

        if (Objects.nonNull(existingVillages)) {
            existingVillages.forEach(village -> metaVillages.put(village.getName(), village));
        }

        villages.forEach(village -> {
            if (!metaVillages.containsKey(village.getName().strip())) {
                villageRepository.save(new Village(village.getName().strip(), village.getCode(), village.getType(), chiefdom.getCountryId(), chiefdom.getDistrictId(), chiefdom.getId()));
            }
        });
    }

    /**
     * {@inheritDoc}
     */
    public byte[] downloadRegionFile(Long countryId, List<String> appTypes) {
        return downloadRegionFile(countryId, appTypes, null, null, null, null, null);
    }

    /**
     * {@inheritDoc}
     */
    public byte[] downloadRegionFile(Long countryId, List<String> appTypes, String searchTerm, List<Long> divisionIds,
            List<Long> districtIds, List<Long> chiefdomIds, List<Long> villageIds) {
        List<Map<String, Object>> regionDetails = getRegionDetailsForDownload(countryId, searchTerm, divisionIds,
                districtIds, chiefdomIds, villageIds);

        try (Workbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet(AdminConstants.WORKSHEET);
            boolean isCommunity = appTypes.stream().allMatch(Constants.APP_TYPE_COMMUNITY :: equals);
            Map<String, Object> displayValues = getDisplayValuesByCountryId(countryId);

            // Set headers based on the type
            if (!isCommunity) {
                setNonCommunityHeaders(sheet);
            } else {
                setCommunityHeaders(sheet, displayValues);
            }

            // Populate data rows
            int rowNum = 1;
            for (Map<String, Object> details : regionDetails) {
                Row row = sheet.createRow(rowNum++);
                if (!isCommunity) {
                    populateNonCommunityRow(row, details);
                } else {
                    populateCommunityRow(row, details);
                }
            }
            workbook.write(byteArrayOutputStream);
            Logger.logInfo("Excel file generated successfully.");
            return byteArrayOutputStream.toByteArray();

        } catch (IOException e) {
            throw new SpiceValidation(10004);
        }
    }

    /**
     * Fetches the region-details rows for the export, applying the search term and division/district/chiefdom/village
     * filters when requested (i.e. when the corresponding list is non-null and non-empty, or the search term is
     * non-blank), otherwise falling back to the plain country-scoped query. An invalid search term (failing the
     * same validation as the {@code /region-details} listing) yields no rows rather than an unfiltered export.
     */
    private List<Map<String, Object>> getRegionDetailsForDownload(Long countryId, String searchTerm, List<Long> divisionIds,
            List<Long> districtIds, List<Long> chiefdomIds, List<Long> villageIds) {
        boolean filterByDivisionIds = Objects.nonNull(divisionIds) && !divisionIds.isEmpty();
        boolean filterByDistrictIds = Objects.nonNull(districtIds) && !districtIds.isEmpty();
        boolean filterByChiefdomIds = Objects.nonNull(chiefdomIds) && !chiefdomIds.isEmpty();
        boolean filterByVillageIds = Objects.nonNull(villageIds) && !villageIds.isEmpty();
        boolean hasSearchTerm = StringUtils.isNotBlank(searchTerm);

        if (hasSearchTerm && !CommonUtil.isValidSearchData(searchTerm, Constants.SEARCH_TERM)) {
            return List.of();
        }

        if (!filterByDivisionIds && !filterByDistrictIds && !filterByChiefdomIds && !filterByVillageIds && !hasSearchTerm) {
            return villageRepository.getRegionDetails(countryId);
        }

        List<Long> placeholder = List.of(-1L);
        return villageRepository.getRegionDetails(countryId, searchTerm,
                filterByDivisionIds, filterByDivisionIds ? divisionIds : placeholder,
                filterByDistrictIds, filterByDistrictIds ? districtIds : placeholder,
                filterByChiefdomIds, filterByChiefdomIds ? chiefdomIds : placeholder,
                filterByVillageIds, filterByVillageIds ? villageIds : placeholder);
    }

    /**
     * <p>
     * This method is set the headers based on the type that isCommunity is true.
     * </p>
     *
     * @param sheet
     */
    private void setNonCommunityHeaders(Sheet sheet) {
        // Create header row
        Row headerRow = sheet.createRow(0);
        headerRow.createCell(0).setCellValue(StringUtils.capitalize(AdminConstants.COUNTRY));
        headerRow.createCell(1).setCellValue(StringUtils.capitalize(AdminConstants.COUNTY));
        headerRow.createCell(2).setCellValue(StringUtil.capitalizeEachWord(AdminConstants.SUB_COUNTY));
        headerRow.createCell(3).setCellValue(StringUtils.capitalize(AdminConstants.VILLAGE));
    }

    /**
     * <p>
     * This method is set the headers based on the type that isCommunity is false.
     * </p>
     *
     * @param sheet
     */
    private void setCommunityHeaders(Sheet sheet, Map<String, Object> displayValues) {
        // Create header row: Country, Country code, Division, Division code, District, District code, Chiefdom, Chiefdom code, Village, Village code, SubVillage, SubVillage code
        String divisionLabel = getHeaderDisplayValue(displayValues, AdminConstants.DIVISION);
        String districtLabel = getHeaderDisplayValue(displayValues, AdminConstants.DISTRICT);
        String chiefdomLabel = getHeaderDisplayValue(displayValues, AdminConstants.CHIEFDOM);
        String villageLabel = getHeaderDisplayValue(displayValues, AdminConstants.VILLAGE);
        String subVillageLabel = getHeaderDisplayValue(displayValues, AdminConstants.SUB_VILLAGE);

        Row headerRow = sheet.createRow(0);
        headerRow.createCell(0).setCellValue(AdminConstants.COUNTRY);
        headerRow.createCell(1).setCellValue(AdminConstants.COUNTRY_CODE);
        headerRow.createCell(2).setCellValue(divisionLabel);
        headerRow.createCell(3).setCellValue(divisionLabel + AdminConstants.HEADER_CODE_SUFFIX);
        headerRow.createCell(4).setCellValue(districtLabel);
        headerRow.createCell(5).setCellValue(districtLabel + AdminConstants.HEADER_CODE_SUFFIX);
        headerRow.createCell(6).setCellValue(chiefdomLabel);
        headerRow.createCell(7).setCellValue(chiefdomLabel + AdminConstants.HEADER_CODE_SUFFIX);
        headerRow.createCell(8).setCellValue(villageLabel);
        headerRow.createCell(9).setCellValue(villageLabel + AdminConstants.HEADER_CODE_SUFFIX);
        headerRow.createCell(10).setCellValue(subVillageLabel);
        headerRow.createCell(11).setCellValue(subVillageLabel + AdminConstants.HEADER_CODE_SUFFIX);
    }

    /**
     * Returns country display values used for custom region naming in export.
     * Called once per export; a single DB query is performed.
     */
    private Map<String, Object> getDisplayValuesByCountryId(Long countryId) {
        if (Objects.isNull(countryId)) {
            Logger.logWarn("Country id is null while fetching display values for region export. Falling back to defaults.");
            return Map.of();
        }
        try {
            Country country = countryRepository.findByIdAndIsDeletedFalseAndIsActiveTrue(countryId);
            if (Objects.isNull(country) || Objects.isNull(country.getDisplayValues())) {
                Logger.logWarn("No display values found for country id: " + countryId + ". Falling back to defaults.");
                return Map.of();
            }
            return country.getDisplayValues();
        } catch (Exception e) {
            Logger.logWarn("Failed to fetch display values for country id: " + countryId + ". Falling back to defaults. Error: " + e.getMessage());
            return Map.of();
        }
    }

    /**
     * Resolves export header name from country display values with fallback to the default key.
     */
    private String getHeaderDisplayValue(Map<String, Object> displayValues, String defaultValue) {
        if (Objects.isNull(displayValues) || displayValues.isEmpty()) {
            return defaultValue;
        }
        if (StringUtils.isBlank(defaultValue)) {
            return defaultValue;
        }
        String normalizedDefault = normalizeHeaderKey(defaultValue);
        for (Map.Entry<String, Object> entry : displayValues.entrySet()) {
            String key = entry.getKey();
            if (StringUtils.isBlank(key) || !normalizeHeaderKey(key).equals(normalizedDefault)) {
                continue;
            }
            String headerValue = resolveHeaderValueFromEntry(entry.getValue());
            return StringUtils.isNotBlank(headerValue) ? headerValue.strip() : defaultValue;
        }
        return defaultValue;
    }

    private static String normalizeHeaderKey(String key) {
        return key == null ? Constants.EMPTY : key.toLowerCase().replace(" ", Constants.EMPTY);
    }

    private static String resolveHeaderValueFromEntry(Object value) {
        if (value instanceof Map<?, ?> displayLabelMap) {
            Object singularLabel = displayLabelMap.get(AdminConstants.DISPLAY_KEY_SINGULAR);
            if (Objects.nonNull(singularLabel) && StringUtils.isNotBlank(String.valueOf(singularLabel))) {
                return String.valueOf(singularLabel);
            }
            Object pluralLabel = displayLabelMap.get(AdminConstants.DISPLAY_KEY_PLURAL);
            return Objects.nonNull(pluralLabel) ? String.valueOf(pluralLabel) : null;
        }
        return Objects.nonNull(value) ? String.valueOf(value) : null;
    }

    /**
     * <p>
     * This method is populate the rows based on the type that isCommunity is true.
     * </p>
     *
     * @param row
     * @param details
     */
    private void populateNonCommunityRow(Row row, Map<String, Object> details) {
        String countryName = Objects.nonNull(details.get(AdminConstants.KEY_COUNTRY_NAME))
                ? String.valueOf(details.get(AdminConstants.KEY_COUNTRY_NAME)) : Constants.EMPTY;
        String districtName = Objects.nonNull(details.get(AdminConstants.KEY_DISTRICT_NAME))
                ? String.valueOf(details.get(AdminConstants.KEY_DISTRICT_NAME)) : Constants.EMPTY;
        String chiefdomName = Objects.nonNull(details.get(AdminConstants.KEY_CHIEFDOM_NAME))
                ? String.valueOf(details.get(AdminConstants.KEY_CHIEFDOM_NAME)) : Constants.EMPTY;
        String villageName = Objects.nonNull(details.get(AdminConstants.KEY_VILLAGE_NAME))
                ? String.valueOf(details.get(AdminConstants.KEY_VILLAGE_NAME)) : Constants.EMPTY;
        row.createCell(0).setCellValue(countryName);
        row.createCell(1).setCellValue(districtName);
        row.createCell(2).setCellValue(chiefdomName);
        row.createCell(3).setCellValue(villageName);
    }

    /**
     * <p>
     * This method is populate the rows based on the type that isCommunity is false.
     * </p>
     *
     * @param row
     * @param details
     */
    private void populateCommunityRow(Row row, Map<String, Object> details) {
        String countryName = Objects.nonNull(details.get(AdminConstants.KEY_COUNTRY_NAME))
                ? String.valueOf(details.get(AdminConstants.KEY_COUNTRY_NAME)) : Constants.EMPTY;
        String countryCode = Objects.nonNull(details.get(AdminConstants.KEY_COUNTRY_CODE))
                ? String.valueOf(details.get(AdminConstants.KEY_COUNTRY_CODE)) : Constants.EMPTY;
        String divisionName = Objects.nonNull(details.get(AdminConstants.KEY_DIVISION_NAME))
                ? String.valueOf(details.get(AdminConstants.KEY_DIVISION_NAME)) : Constants.EMPTY;
        String divisionCode = Objects.nonNull(details.get(AdminConstants.KEY_DIVISION_CODE))
                ? String.valueOf(details.get(AdminConstants.KEY_DIVISION_CODE)) : Constants.EMPTY;
        String districtName = Objects.nonNull(details.get(AdminConstants.KEY_DISTRICT_NAME))
                ? String.valueOf(details.get(AdminConstants.KEY_DISTRICT_NAME)) : Constants.EMPTY;
        String districtCode = Objects.nonNull(details.get(AdminConstants.KEY_DISTRICT_CODE))
                ? String.valueOf(details.get(AdminConstants.KEY_DISTRICT_CODE)) : Constants.EMPTY;
        String chiefdomName = Objects.nonNull(details.get(AdminConstants.KEY_CHIEFDOM_NAME))
                ? String.valueOf(details.get(AdminConstants.KEY_CHIEFDOM_NAME)) : Constants.EMPTY;
        String chiefdomCode = Objects.nonNull(details.get(AdminConstants.KEY_CHIEFDOM_CODE))
                ? String.valueOf(details.get(AdminConstants.KEY_CHIEFDOM_CODE)) : Constants.EMPTY;
        String villageName = Objects.nonNull(details.get(AdminConstants.KEY_VILLAGE_NAME))
                ? String.valueOf(details.get(AdminConstants.KEY_VILLAGE_NAME)) : Constants.EMPTY;
        String villageCode = Objects.nonNull(details.get(AdminConstants.KEY_VILLAGE_CODE))
                ? String.valueOf(details.get(AdminConstants.KEY_VILLAGE_CODE)) : Constants.EMPTY;
        String subVillageName = Objects.nonNull(details.get(AdminConstants.KEY_SUB_VILLAGE_NAME))
                ? String.valueOf(details.get(AdminConstants.KEY_SUB_VILLAGE_NAME)) : Constants.EMPTY;
        String subVillageCode = Objects.nonNull(details.get(AdminConstants.KEY_SUB_VILLAGE_CODE))
                ? String.valueOf(details.get(AdminConstants.KEY_SUB_VILLAGE_CODE)) : Constants.EMPTY;
        row.createCell(0).setCellValue(countryName);
        row.createCell(1).setCellValue(countryCode);
        row.createCell(2).setCellValue(divisionName);
        row.createCell(3).setCellValue(divisionCode);
        row.createCell(4).setCellValue(districtName);
        row.createCell(5).setCellValue(districtCode);
        row.createCell(6).setCellValue(chiefdomName);
        row.createCell(7).setCellValue(chiefdomCode);
        row.createCell(8).setCellValue(villageName);
        row.createCell(9).setCellValue(villageCode);
        row.createCell(10).setCellValue(subVillageName);
        row.createCell(11).setCellValue(subVillageCode);
    }


    /**
     * <p>
     * This method used to get village details based on the villageId.
     * </p>
     *
     * @param id the villageId
     * @return Long village memberSequence details.
     */
    @Override
    public Long getMemberSequenceByVillageId(Long id) {
        return villageRepository.getMemberSequenceByVillageId(id);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Long getHouseholdSequenceByVillageId(Long id) {
        return villageRepository.getHouseholdSequenceByVillageId(id);
    }

    /**
     * {@inheritDoc}
     *
     */
    @Override
    public VillageDTO getVillageDetailsByVillageId(Long id) {
        ModelMapper mapper = new ModelMapper();
        return mapper.map(villageRepository.findByIdAndIsDeletedFalseAndIsActiveTrue( id), VillageDTO.class);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<ProgramOrganizerUserSummaryDTO> getProgramOrganizersByVillageIds(List<Long> villageIds) {
        if (villageIds == null || villageIds.isEmpty()) {
            return Collections.emptyList();
        }
        try {
            ResponseEntity<List<ProgramOrganizerUserSummaryDTO>> response = userServiceApiInterface
                    .getProgramOrganizersByVillageIds(CommonUtil.getAuthToken(), CommonUtil.getClient(), villageIds);
            List<ProgramOrganizerUserSummaryDTO> body = response != null ? response.getBody() : null;
            return body != null ? body : Collections.emptyList();
        } catch (Exception e) {
            Logger.logError("getProgramOrganizersByVillageIds: failed to fetch Program Organizers for villageIds="
                    + villageIds + ", error=" + e.getMessage(), e);
            throw e;
        }
    }
}

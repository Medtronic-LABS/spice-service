package com.mdtlabs.coreplatform.adminservice.service.impl;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.PosixFilePermissions;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalInt;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.stream.Collectors;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.Semaphore;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

import com.mdtlabs.coreplatform.commonservice.common.ErrorConstants;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO;
import jakarta.annotation.PostConstruct;
import javax.sql.DataSource;
import org.apache.commons.lang3.StringUtils;
import org.apache.poi.openxml4j.exceptions.OpenXML4JException;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.xml.sax.SAXException;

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
import com.mdtlabs.coreplatform.adminservice.service.geoscope.GeoScopeService;
import com.mdtlabs.coreplatform.commonservice.common.geoscope.GeoScope;
import com.mdtlabs.coreplatform.adminservice.util.OoxmlZipRepacker;
import com.mdtlabs.coreplatform.adminservice.util.UploadWorkerSizing;
import com.mdtlabs.coreplatform.adminservice.util.XlsxSheetStreamReader;
import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.adminservice.constants.FieldConstants;
import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.commonservice.common.exception.ForbiddenException;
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
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ShasthyaKormiLinkStatusDTO;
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

    private final DataSource dataSource;

    private final GeoScopeService geoScopeService;

    /** At most this many rejected rows are listed in an upload result; {@code rejected} still counts them all. */
    private static final int MAX_REPORTED_REJECTED_ROWS = 1000;

    /**
     * Allows {@link AdminConstants#UPLOAD_MAX_CONCURRENT_PER_POD} region upload at a time per application instance.
     * The service is a singleton, so every request handled by this pod shares this one semaphore. It is not a
     * deployment-wide limit: with several pods, one upload per pod may run at once.
     */
    private final Semaphore uploadPermit = new Semaphore(AdminConstants.UPLOAD_MAX_CONCURRENT_PER_POD);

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

    /** Entity labels used in upload log messages. */
    private static final String LABEL_DISTRICT = "district";
    private static final String LABEL_CHIEFDOM = "chiefdom";
    private static final String LABEL_DIVISION = "division";
    private static final String LABEL_VILLAGE = "village";
    private static final String LABEL_SUB_VILLAGE = "sub-village";
    private static final String LABEL_SUB_VILLAGE_SPACED = "sub village";
    private static final String MSG_CODE_QUOTE = " code '";
    private static final String MSG_CONFLICTS_WITH_STORED_CODE = "' conflicts with stored code '";
    private static final String MSG_FOR = "' for ";
    private static final String MSG_ALREADY_EXISTS = "' already exists";
    private static final String MSG_ALREADY_EXISTS_AS = "' already exists as '";
    private static final String MSG_SKIP_DUPLICATE_VILLAGE = "Skipping row due to duplicate village: ";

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
        private final AtomicInteger rejected = new AtomicInteger();
        // rows run on parallel workers, so rejected rows are collected in a thread-safe queue
        private final ConcurrentLinkedQueue<RegionUploadResult.RejectedRow> rejectedRows = new ConcurrentLinkedQueue<>();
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

        /**
         * Records a row rejected by the District-scope rules (UHIS-3796). Only the first
         * {@link #MAX_REPORTED_REJECTED_ROWS} recorded are kept for the result; all are counted.
         *
         * @param rowNum 0-based sheet row index (the header is row 0)
         */
        void reject(int rowNum, String location, String reason) {
            if (rejected.incrementAndGet() <= MAX_REPORTED_REJECTED_ROWS) {
                rejectedRows.add(new RegionUploadResult.RejectedRow(rowNum + 1, location, reason));
            }
        }

        RegionUploadResult toResult() {
            List<RegionUploadResult.RejectedRow> sorted = new ArrayList<>(rejectedRows);
            sorted.sort(Comparator.comparingInt(RegionUploadResult.RejectedRow::getRowNumber));
            return new RegionUploadResult(matched.get(), created.get(), rejected.get(), sorted);
        }
    }

    private record HandleDistrictRequest(
            String countryName, String districtName, String districtCode, Long countryId,
            Long divisionId, String divisionName,
            Map<String, Map<String, Map<String, Object>>> countryDistrict,
            Map<String, Map<String, Map<String, Object>>> countryDivision,
            boolean isCommunity) {}

    /** A district or chiefdom to resolve under its parent ({@code parentName}/{@code parentId}) in {@code regionMap}. */
    private record RegionRequest(
            String regionType, String parentName, String regionName, String regionCode, Long parentId,
            Map<String, Map<String, Map<String, Object>>> regionMap, boolean isCommunity, Long countryId) {}

    private record DivisionRequest(
            String countryName, String divisionName, String divisionCode, Long countryId,
            Map<String, Map<String, Map<String, Object>>> countryDivision, boolean isCommunity) {}

    private record HandleSubVillageRequest(
            String villageName, String subVillageName, String subVillageCode, Long villageId,
            Long countryId, Long districtId, Long chiefdomId, Map<Long, Object> subVillageLocks) {}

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
            UploadStats stats,
            Set<String> syncedCountryCodes,
            UploadScope scope) {}

    /**
     * Assigned districts (and their divisions) of a {@code DISTRICT}-scoped uploader, or null for an uploader with
     * no District scope. Resolved once on the request thread, because the row workers have no user context.
     */
    private record UploadScope(List<District> districts, Map<Long, Division> divisionsById) {}

    public VillageServiceImpl(ChiefdomRepository chiefdomRepository, CountryRepository countryRepository,
            DistrictRepository districtRepository, DivisionRepository divisionRepository,
            OrganizationRepository organizationRepository, SubVillageRepository subVillageRepository,
            VillageRepository villageRepository, SubVillageService subVillageService,
            RedisTemplate<String, Map<Long, List<Long>>> redisTemplate, CountryService countryService, StringRedisTemplate stringRedisTemplate,
            UserServiceApiInterface userServiceApiInterface, DataSource dataSource, GeoScopeService geoScopeService) {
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
        this.dataSource = dataSource;
        this.geoScopeService = geoScopeService;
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
     * Upper bound on the fixed pool size for parallel region upload; the effective size is further capped by the
     * database connection pool (see {@link #effectiveUploadWorkers()}).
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
     * Max compressed size of an uploaded workbook in bytes. Override via {@code region.upload.max-file-size-bytes}
     * (default 15 MiB, the same as {@code spring.servlet.multipart.max-file-size}).
     */
    @Value("${region.upload.max-file-size-bytes:" + AdminConstants.DEFAULT_UPLOAD_MAX_FILE_SIZE_BYTES + "}")
    private long uploadMaxFileSizeBytes = AdminConstants.DEFAULT_UPLOAD_MAX_FILE_SIZE_BYTES;

    /**
     * Max non-empty data rows per upload (default 100,000, see {@link AdminConstants#DEFAULT_UPLOAD_MAX_ROWS}). Enforced
     * server-side while the sheet is scanned, whatever the client sends. Override via {@code region.upload.max-rows}.
     */
    @Value("${region.upload.max-rows:" + AdminConstants.DEFAULT_UPLOAD_MAX_ROWS + "}")
    private long uploadMaxRows = AdminConstants.DEFAULT_UPLOAD_MAX_ROWS;

    /** Max columns in any row. Override via {@code region.upload.max-columns}. */
    @Value("${region.upload.max-columns:" + AdminConstants.DEFAULT_UPLOAD_MAX_COLUMNS + "}")
    private int uploadMaxColumns = AdminConstants.DEFAULT_UPLOAD_MAX_COLUMNS;

    /** Max uncompressed size of the worksheet XML. Override via {@code region.upload.max-uncompressed-bytes}. */
    @Value("${region.upload.max-uncompressed-bytes:" + AdminConstants.DEFAULT_UPLOAD_MAX_UNCOMPRESSED_BYTES + "}")
    private long uploadMaxUncompressedBytes = AdminConstants.DEFAULT_UPLOAD_MAX_UNCOMPRESSED_BYTES;

    /**
     * Max uncompressed size of the shared-strings part, the only workbook content held in heap while streaming.
     * Override via {@code region.upload.max-shared-strings-bytes}.
     */
    @Value("${region.upload.max-shared-strings-bytes:" + AdminConstants.DEFAULT_UPLOAD_MAX_SHARED_STRINGS_BYTES + "}")
    private long uploadMaxSharedStringsBytes = AdminConstants.DEFAULT_UPLOAD_MAX_SHARED_STRINGS_BYTES;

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
        if (file.getSize() > uploadMaxFileSizeBytes) {
            Logger.logError("Upload rejected: file size " + file.getSize() + " exceeds " + uploadMaxFileSizeBytes);
            throw new BadRequestException(AdminConstants.UPLOAD_LIMIT_ERROR_CODE,
                    String.format(AdminConstants.MSG_UPLOAD_FILE_TOO_LARGE, uploadMaxFileSizeBytes));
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

    private UploadContext buildUploadContext(List<String> appTypes, List<String> header, Long countryId) {
        Map<String, Long> countryMap = new ConcurrentHashMap<>();
        Map<String, Map<String, Map<String, Object>>> countryDistrict = new ConcurrentHashMap<>();
        Map<String, Map<String, Map<String, Object>>> countryDivision = new ConcurrentHashMap<>();
        Map<String, Map<String, Map<String, Object>>> divisionDistrict = new ConcurrentHashMap<>();
        Map<String, Map<String, Map<String, Object>>> districtChiefdom = new ConcurrentHashMap<>();
        Map<String, Map<String, Map<String, Object>>> chiefdomVillage = new ConcurrentHashMap<>();
        setMetaData(countryMap, countryDistrict, countryDivision, divisionDistrict, districtChiefdom, chiefdomVillage);
        boolean isCommunity = appTypes.stream().allMatch(Constants.APP_TYPE_COMMUNITY::equals);
        Map<String, String> headerLabels = validateSheetHeadersAndGetHeaderLabels(header, countryId, isCommunity);
        // Per-upload map so concurrent uploads never clear each other's per-village locks.
        Map<Long, Object> subVillageLocks = new ConcurrentHashMap<>();
        return new UploadContext(isCommunity, headerLabels, countryMap, countryDistrict, countryDivision,
                districtChiefdom, chiefdomVillage, subVillageLocks, new UploadStats(), ConcurrentHashMap.newKeySet(),
                resolveUploadScope());
    }

    /**
     * The uploader's assigned districts when the uploader is {@code DISTRICT}-scoped (DSO, HO, Divisional Manager),
     * otherwise null (no scope rules). A District-scoped uploader with no districts gets an empty scope, so every
     * row is rejected.
     */
    private UploadScope resolveUploadScope() {
        GeoScope geoScope = geoScopeService.resolveForCurrentUser();
        if (Objects.isNull(geoScope) || !geoScope.isDistrictScoped()) {
            return null;
        }
        List<District> districts = geoScope.hasNoAccess() ? List.of()
                : districtRepository.findAllById(geoScope.getDistrictIds()).stream()
                        .filter(district -> !district.isDeleted())
                        .toList();
        Set<Long> divisionIds = districts.stream().map(District::getDivisionId).filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, Division> divisionsById = divisionIds.isEmpty() ? Map.of()
                : divisionRepository.findAllById(divisionIds).stream()
                        .collect(Collectors.toMap(Division::getId, division -> division, (left, right) -> left));
        return new UploadScope(districts, divisionsById);
    }

    private record UploadRowData(int rowNum, Map<String, String> rowMap) {}

    /**
     * Upload workers to run: the configured {@code region.upload.thread-pool-size} as an upper bound, reduced to what
     * the database connection pool can feed (see {@link UploadWorkerSizing}). When the pool size cannot be read
     * (not a Hikari data source) the configured value is used unchanged.
     *
     * @throws IllegalStateException when the pool is too small for even one worker
     */
    private int effectiveUploadWorkers() {
        int configured = Math.max(1, uploadThreadPoolSize);
        OptionalInt dbMaxPoolSize = UploadWorkerSizing.maxPoolSize(dataSource);
        if (dbMaxPoolSize.isEmpty()) {
            Logger.logWarn("Database pool size unknown; region upload uses the configured " + configured + " worker(s)");
            return configured;
        }
        try {
            int effective = UploadWorkerSizing.effectiveWorkers(configured, dbMaxPoolSize.getAsInt());
            if (effective < configured) {
                Logger.logWarn("Region upload workers reduced from " + configured + " to " + effective
                        + " to fit database pool maximum " + dbMaxPoolSize.getAsInt());
            }
            return effective;
        } catch (IllegalStateException e) {
            Logger.logError(e.getMessage());
            throw e;
        }
    }

    /** Logs the effective upload worker count at startup so an undersized pool is visible before the first upload. */
    @PostConstruct
    void logUploadWorkerLimit() {
        try {
            Logger.logInfo("Region upload will use " + effectiveUploadWorkers() + " worker(s)");
        } catch (IllegalStateException _) {
            Logger.logWarn("Region upload is disabled until the database pool maximum is at least "
                    + UploadWorkerSizing.minimumPoolSize());
        }
    }

    /**
     * Streams the sheet and processes it in bounded batches: the sheet is parsed on this thread (POI's event
     * reader is not thread-safe) while a fixed pool persists up to {@code chunkSize} rows per batch. At most
     * {@code poolSize} batches are queued or running, so heap use stays bounded however many rows the file has.
     * <p>
     * Transaction behaviour is unchanged from the previous implementation: there is no surrounding
     * transaction, every repository call commits on its own, a failing row or batch is logged and the upload
     * continues, and batches run concurrently. Header validation, the row/column limits and XML well-formedness
     * are verified by {@link XlsxSheetStreamReader#scan()} before the first row is written.
     * </p>
     */
    private void processUploadRows(XlsxSheetStreamReader reader, List<String> header, UploadContext context,
            int poolSize) throws IOException, OpenXML4JException, SAXException {
        int chunkSize = Math.max(1, uploadChunkSize);
        Logger.logInfo("Processing upload rows in batches of " + chunkSize
                + " using fixed pool of " + poolSize + " thread(s)");

        // Fixed pool caps DB/connection pressure vs creating one thread per chunk.
        ExecutorService executor = Executors.newFixedThreadPool(poolSize);
        UploadBatchDispatcher dispatcher = new UploadBatchDispatcher(executor, poolSize, chunkSize,
                buildHeaderKeys(header), context);
        try {
            reader.forEachRow(dispatcher);
            dispatcher.flush();
            dispatcher.awaitCompletion();
        } catch (IOException | OpenXML4JException | SAXException | RuntimeException e) {
            dispatcher.cancel();
            throw e;
        } finally {
            executor.shutdown();
            try {
                if (!executor.awaitTermination(Math.max(1, uploadExecutorAwaitMinutes), TimeUnit.MINUTES)) {
                    executor.shutdownNow();
                }
            } catch (InterruptedException _) {
                executor.shutdownNow();
                Thread.currentThread().interrupt();
            }
            // already terminated (or interrupted by shutdownNow above), so this returns without waiting long
            executor.close();
        }
    }

    /**
     * Collects rows into batches of at most {@code chunkSize} and submits each full batch to the pool, blocking the
     * parsing thread while {@code poolSize} batches are already queued or running.
     */
    private final class UploadBatchDispatcher implements XlsxSheetStreamReader.RowConsumer {

        private final ExecutorService executor;
        private final Semaphore inFlight;
        private final int chunkSize;
        private final List<String> headerKeys;
        private final UploadContext context;
        private final List<Future<?>> futures = new ArrayList<>();
        private volatile boolean cancelled;
        private List<UploadRowData> batch;

        UploadBatchDispatcher(ExecutorService executor, int poolSize, int chunkSize, List<String> headerKeys,
                UploadContext context) {
            this.executor = executor;
            this.inFlight = new Semaphore(poolSize);
            this.chunkSize = chunkSize;
            this.headerKeys = headerKeys;
            this.context = context;
            this.batch = new ArrayList<>(chunkSize);
        }

        @Override
        public void accept(int rowNum, List<String> cells) {
            if (rowNum == AdminConstants.ZERO) {
                return;
            }
            batch.add(new UploadRowData(rowNum, buildRowMap(cells, headerKeys)));
            if (batch.size() >= chunkSize) {
                flush();
            }
        }

        void flush() {
            if (batch.isEmpty()) {
                return;
            }
            List<UploadRowData> full = batch;
            batch = new ArrayList<>(chunkSize);
            try {
                inFlight.acquire();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                Logger.logError("Upload processing interrupted: " + e.getMessage());
                throw new DataNotFoundException(10003);
            }
            futures.add(executor.submit(() -> {
                try {
                    if (!cancelled) {
                        processUploadRowBatch(full, context);
                    }
                } finally {
                    inFlight.release();
                }
            }));
        }

        void cancel() {
            cancelled = true;
        }

        /** Waits for every batch; a failed batch is logged so it does not abort the upload. */
        void awaitCompletion() {
            try {
                for (Future<?> future : futures) {
                    awaitBatch(future);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                Logger.logError("Upload processing interrupted: " + e.getMessage());
                throw new DataNotFoundException(10003);
            }
        }

        private void awaitBatch(Future<?> future) throws InterruptedException {
            try {
                future.get();
            } catch (ExecutionException e) {
                Throwable cause = e.getCause();
                Logger.logError("Upload chunk failed (continuing remaining chunks): "
                        + (cause != null ? cause.getMessage() : e.getMessage()));
            }
        }

        /**
         * Processes one batch; per-row errors are logged so a single bad row does not fail the batch.
         */
        private void processUploadRowBatch(List<UploadRowData> rows, UploadContext uploadContext) {
            for (UploadRowData rowData : rows) {
                try {
                    processParsedUploadRow(rowData.rowNum(), rowData.rowMap(), uploadContext);
                } catch (Exception e) {
                    Logger.logError("Invalid data at row " + rowData.rowNum() + ": " + e.getMessage());
                }
            }
        }
    }

    /** Header names as used to key row maps: trimmed and lower-cased, computed once per upload. */
    private static List<String> buildHeaderKeys(List<String> header) {
        List<String> keys = new ArrayList<>(header.size());
        for (String value : header) {
            keys.add(value.trim().toLowerCase());
        }
        return keys;
    }

    private static Map<String, String> buildRowMap(List<String> cells, List<String> headerKeys) {
        Map<String, String> rowMap = new HashMap<>();
        for (int colIndex = 0; colIndex < headerKeys.size(); colIndex++) {
            rowMap.put(headerKeys.get(colIndex), colIndex < cells.size() ? cells.get(colIndex).strip() : Constants.EMPTY);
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
        if (Objects.nonNull(context.scope())) {
            persistScopedUploadRow(parsed, context, resolvedCountryId, rowNum);
            return;
        }
        if (context.isCommunity()) {
            updateCountryRegionCodeFromUpload(resolvedCountryId, parsed.countryName(), parsed.countryCode(), rowNum,
                    context.syncedCountryCodes());
        }
        persistHierarchyFromUploadRow(parsed, context, resolvedCountryId, rowNum);
    }

    private void persistHierarchyFromUploadRow(ParsedUploadRow parsed, UploadContext context, Long resolvedCountryId,
            int rowNum) {
        Long divisionId = null;
        if (context.isCommunity() && (StringUtils.isNotBlank(parsed.divisionName()) || StringUtils.isNotBlank(parsed.divisionCode()))) {
            divisionId = handleDivision(new DivisionRequest(parsed.countryName(), parsed.divisionName(),
                    parsed.divisionCode(), resolvedCountryId, context.countryDivision(), context.isCommunity()),
                    context.stats(), rowNum);
        }
        HandleDistrictRequest districtRequest = new HandleDistrictRequest(parsed.countryName(), parsed.districtName(),
                parsed.districtCode(), resolvedCountryId, divisionId, parsed.divisionName(),
                context.countryDistrict(), context.countryDivision(), context.isCommunity());
        Long districtId = handleDistrict(districtRequest, context.stats(), rowNum);
        if (Objects.isNull(districtId)) {
            return;
        }
        persistBelowDistrict(parsed, context, resolvedCountryId, districtId, parsed.districtName(), rowNum);
    }

    /** Resolves or creates the row's upazila (chiefdom), union (village) and sub-village under {@code districtId}. */
    private void persistBelowDistrict(ParsedUploadRow parsed, UploadContext context, Long resolvedCountryId,
            Long districtId, String districtName, int rowNum) {
        Long chiefdomId = handleChiefdom(new RegionRequest(AdminConstants.KEY_CHIEFDOM_NAME, districtName,
                parsed.chiefdomName(), parsed.chiefdomCode(), districtId, context.districtChiefdom(),
                context.isCommunity(), resolvedCountryId), context.stats(), rowNum);
        if (Objects.isNull(chiefdomId)) {
            return;
        }
        HandleVillageRequest villageRequest = new HandleVillageRequest(districtName, parsed.chiefdomName(),
                parsed.villageName(), parsed.villageCode(), resolvedCountryId, districtId, chiefdomId,
                context.chiefdomVillage(), context.isCommunity());
        Long villageId = handleVillage(villageRequest, context.stats(), rowNum);
        if (Objects.nonNull(villageId) && context.isCommunity() && !StringUtils.isEmpty(parsed.subVillageName())) {
            handleSubVillage(new HandleSubVillageRequest(parsed.villageName(), parsed.subVillageName(),
                    parsed.subVillageCode(), villageId, resolvedCountryId, districtId, chiefdomId,
                    context.subVillageLocks()), context.stats(), rowNum);
        }
    }

    /**
     * Upload row of a {@code DISTRICT}-scoped user (UHIS-3796): the row must name one of the user's assigned
     * districts, and its division (when given) must be that district's division. Such rows add upazilas, unions and
     * sub-villages under the district as usual. Every other row is rejected with a reason and the upload continues
     * with the next row. Divisions, districts and the country's region code are never created or changed here:
     * they are master data outside the user's scope.
     */
    private void persistScopedUploadRow(ParsedUploadRow parsed, UploadContext context, Long resolvedCountryId,
            int rowNum) {
        UploadScope scope = context.scope();
        String countryKey = parsed.countryName().toLowerCase();
        District district = findAssignedDistrict(parsed, scope, context.isCommunity());
        String reason;
        if (Objects.isNull(district)) {
            reason = districtExists(parsed, context, countryKey)
                    ? "District '" + parsed.districtName() + "' is not one of your assigned districts"
                    : "Creating District '" + parsed.districtName() + "' is not allowed for your role";
        } else if (!isBlankStoredValue(district.getName()) && !district.getName().equalsIgnoreCase(parsed.districtName())) {
            reason = "District code '" + parsed.districtCode() + "' belongs to '" + district.getName() + "', not '"
                    + parsed.districtName() + "'";
        } else {
            reason = divisionRejectionReason(parsed, district, scope, context, countryKey);
        }
        if (Objects.nonNull(reason)) {
            context.stats().reject(rowNum, describeRowLocation(parsed), reason);
            recordIssue(rowNum, reason);
            return;
        }
        markMatched(context.stats());
        String districtName = isBlankStoredValue(district.getName()) ? parsed.districtName() : district.getName();
        persistBelowDistrict(parsed, context, resolvedCountryId, district.getId(), districtName, rowNum);
    }

    /** Community rows match an assigned district by numeric code, other rows by name. */
    private static District findAssignedDistrict(ParsedUploadRow parsed, UploadScope scope, boolean isCommunity) {
        boolean byCode = isCommunity && StringUtils.isNotBlank(parsed.districtCode());
        for (District district : scope.districts()) {
            boolean matches = byCode ? sameDistrictCode(district.getCode(), parsed.districtCode())
                    : StringUtils.equalsIgnoreCase(district.getName(), parsed.districtName());
            if (matches) {
                return district;
            }
        }
        return null;
    }

    /** True when the row's district already exists (so the row is outside scope rather than a new district). */
    private boolean districtExists(ParsedUploadRow parsed, UploadContext context, String countryKey) {
        Map<String, Map<String, Object>> districts = context.countryDistrict().getOrDefault(countryKey, Map.of());
        if (context.isCommunity() && StringUtils.isNotBlank(parsed.districtCode())) {
            boolean inMap = districts.values().stream().anyMatch(info -> Objects.nonNull(info)
                    && sameDistrictCode(String.valueOf(info.get(FieldConstants.CODE)), parsed.districtCode()));
            return inMap || Objects.nonNull(districtRepository.findByNumericCodeAndIsDeletedFalse(parsed.districtCode()));
        }
        return districts.containsKey(parsed.districtName().toLowerCase());
    }

    /**
     * @return null when the row names no division or names the assigned district's own division, else the reason
     */
    private static String divisionRejectionReason(ParsedUploadRow parsed, District district, UploadScope scope,
            UploadContext context, String countryKey) {
        String divisionName = parsed.divisionName();
        String divisionCode = parsed.divisionCode();
        if (!context.isCommunity() || (StringUtils.isBlank(divisionName) && StringUtils.isBlank(divisionCode))) {
            return null;
        }
        Division division = Objects.isNull(district.getDivisionId()) ? null
                : scope.divisionsById().get(district.getDivisionId());
        if (Objects.nonNull(division)
                && (StringUtils.isBlank(divisionName) || StringUtils.equalsIgnoreCase(division.getName(), divisionName))
                && (StringUtils.isBlank(divisionCode)
                        || StringUtils.equalsIgnoreCase(normalizeRegionCode(division.getCode()).trim(), divisionCode.trim()))) {
            return null;
        }
        String label = StringUtils.isNotBlank(divisionName) ? divisionName : divisionCode;
        Map<String, Map<String, Object>> divisions = context.countryDivision().getOrDefault(countryKey, Map.of());
        boolean divisionExists = (StringUtils.isNotBlank(divisionName) && divisions.containsKey(divisionName.toLowerCase()))
                || (StringUtils.isNotBlank(divisionCode) && divisions.values().stream().anyMatch(info -> Objects.nonNull(info)
                        && StringUtils.equalsIgnoreCase(String.valueOf(info.get(FieldConstants.CODE)).trim(), divisionCode.trim())));
        return divisionExists
                ? "Division '" + label + "' does not contain District '" + parsed.districtName() + "'"
                : "Creating Division '" + label + "' is not allowed for your role";
    }

    /** The row's location names, Division to sub-village, for the rejected-rows list. */
    private static String describeRowLocation(ParsedUploadRow parsed) {
        return java.util.stream.Stream.of(parsed.divisionName(), parsed.districtName(), parsed.chiefdomName(),
                        parsed.villageName(), parsed.subVillageName())
                .filter(StringUtils::isNotBlank)
                .collect(Collectors.joining(" > "));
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
        // UHIS-3796: Area Managers may not upload regions (decided 2026-12-17), as they may not write health
        // facilities (UHIS-3577). Checked first, so a refused caller never reads the file or takes the pod permit.
        if (geoScopeService.currentUserHasRole(Constants.ROLE_AREA_MANAGER)) {
            Logger.logError("Region upload denied for an Area Manager");
            throw new ForbiddenException(20005);
        }
        validateUploadFile(file, countryId);
        // fail before taking the lock if the database pool cannot support an upload worker
        int uploadWorkers = effectiveUploadWorkers();

        // One upload per pod. Non-blocking, taken before the file is read or any workbook memory is allocated, and
        // released last (after the fingerprint lock, the executor and the temp file are gone) so the pod is only
        // "free" once the previous upload has really finished.
        if (!uploadPermit.tryAcquire()) {
            Logger.logWarn("Region upload rejected: another upload is being processed by this instance");
            throw new BadRequestException(AdminConstants.UPLOAD_BUSY_ERROR_CODE, AdminConstants.MSG_UPLOAD_POD_BUSY);
        }
        try {
            return uploadWithFingerprintLock(file, appTypes, countryId, uploadWorkers);
        } finally {
            uploadPermit.release();
        }
    }

    /**
     * Runs one upload under the file-and-country fingerprint lock (shared across pods through Redis). Must only be
     * called while holding {@link #uploadPermit}.
     */
    private RegionUploadResult uploadWithFingerprintLock(MultipartFile file, List<String> appTypes, Long countryId,
            int uploadWorkers) {
        String fingerprint = computeUploadFingerprint(file, countryId);
        String lockKey = "upload:lock:" + fingerprint;
        Duration lockTtl = uploadLockTtl();

        Boolean acquired = stringRedisTemplate.opsForValue()
                .setIfAbsent(lockKey, "PROCESSING", lockTtl);

        if (Boolean.FALSE.equals(acquired)) {
            Logger.logWarn("Duplicate upload request detected and ignored for fingerprint: " + fingerprint);
            throw new BadRequestException(AdminConstants.UPLOAD_BUSY_ERROR_CODE,
                    "This file is already being processed. Please wait for it to complete.");
        }

        ScheduledExecutorService lockHeartbeat = null;
        Path tempFile = null;
        try {
            lockHeartbeat = startUploadLockHeartbeat(lockKey, lockTtl);
            tempFile = createOwnerOnlyUploadTempFile();
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, tempFile, StandardCopyOption.REPLACE_EXISTING);
            }
            try (XlsxSheetStreamReader reader = XlsxSheetStreamReader.open(tempFile, uploadLimits())) {
                XlsxSheetStreamReader.ScanResult scan = reader.scan();
                if (!scan.sheetFound()) {
                    Logger.logError(AdminConstants.MSG_EXCEL_NO_SHEETS);
                    throw new DataNotFoundException(10003);
                }
                UploadContext context = buildUploadContext(appTypes, scan.header(), countryId);
                processUploadRows(reader, scan.header(), context, uploadWorkers);
                redisTemplate.delete(Constants.ORGANIZATION_REDIS_KEY);
                return context.stats().toResult();
            }
        } catch (DataNotFoundException | BadRequestException e) {
            // Re-throw as-is (e.g. header validation, row/column limits)
            throw e;
        } catch (IOException | OpenXML4JException | SAXException ioException) {
            Logger.logError("Error reading Excel file: " + ioException.getMessage());
            Logger.logError(StringUtil.constructString(ErrorConstants.INVALID_FILE));
            throw new DataNotFoundException(10003);
        } catch (Exception e) {
            Logger.logError("Unexpected error processing file: " + e.getMessage());
            Logger.logError(StringUtil.constructString(ErrorConstants.INVALID_FILE));
            throw new DataNotFoundException(10003);
        } finally {
            deleteUploadTempFile(tempFile);
            stopUploadLockHeartbeat(lockHeartbeat);
            stringRedisTemplate.delete(lockKey);
        }
    }

    private XlsxSheetStreamReader.Limits uploadLimits() {
        return new XlsxSheetStreamReader.Limits(uploadMaxRows, uploadMaxColumns, uploadMaxUncompressedBytes,
                uploadMaxSharedStringsBytes);
    }

    /**
     * Creates the upload spool file readable and writable by the service user only, so other local users cannot read
     * or replace it in the shared temp directory (Sonar java:S5443).
     */
    private static Path createOwnerOnlyUploadTempFile() throws IOException {
        if (FileSystems.getDefault().supportedFileAttributeViews().contains(AdminConstants.POSIX_FILE_ATTRIBUTE_VIEW)) {
            return Files.createTempFile(AdminConstants.UPLOAD_TEMP_FILE_PREFIX, AdminConstants.FILE_EXT_XLSX,
                    PosixFilePermissions.asFileAttribute(
                            PosixFilePermissions.fromString(AdminConstants.OWNER_ONLY_FILE_PERMISSIONS)));
        }
        Path spoolDir = Path.of(System.getProperty(AdminConstants.USER_HOME_PROPERTY),
                AdminConstants.UPLOAD_SPOOL_PARENT_DIR, AdminConstants.UPLOAD_SPOOL_DIR);
        Files.createDirectories(spoolDir);
        return Files.createTempFile(spoolDir, AdminConstants.UPLOAD_TEMP_FILE_PREFIX, AdminConstants.FILE_EXT_XLSX);
    }

    private static void deleteUploadTempFile(Path tempFile) {
        if (Objects.isNull(tempFile)) {
            return;
        }
        try {
            Files.deleteIfExists(tempFile);
        } catch (IOException e) {
            Logger.logWarn("Unable to delete upload temp file: " + e.getMessage());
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
        } catch (InterruptedException _) {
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
     * @param request the region type, its parent (name and id), the region name and code, the existing-region
     *                map, the community flag and the country id
     * @param stats   upload counters, may be null
     * @param rowNum  sheet row for log messages
     * @return The ID of the processed or newly created region, or null if a duplicate was found
     */
    private Long handleRegion(RegionRequest request, UploadStats stats, int rowNum) {
        Map<String, Map<String, Object>> regions = request.regionMap().computeIfAbsent(
                request.parentName().toLowerCase(), k -> new ConcurrentHashMap<>());
        synchronized (regions) {
            Long mappedId = findRegionIdInMap(regions, request, rowNum);
            if (mappedId != null) {
                if (mappedId == Long.MIN_VALUE) {
                    return null;
                }
                markMatched(stats);
                return mappedId;
            }
            if (request.isCommunity() && StringUtils.isNotBlank(request.regionCode())) {
                Long dbId = findExistingRegionInDb(request, regions, stats, rowNum);
                if (dbId != null) {
                    if (dbId == Long.MIN_VALUE) {
                        return null;
                    }
                    return dbId;
                }
            }

            Long parentTenantId = getParentTenantId(regions, null);
            if (parentTenantId == null) {
                parentTenantId = resolveParentTenantIdForNewRegion(request.regionType(), request.parentId());
            }
            if (parentTenantId == null) {
                parentTenantId = request.parentId();
            }

            Long regionId = insertRegion(request, parentTenantId, stats, rowNum);
            if (regionId == null) {
                return null;
            }
            registerRegionInMaps(regions, request.regionMap(), request.parentName(), request.regionName(),
                    regionId, request.regionCode(), parentTenantId);
            return regionId;
        }
    }

    /**
     * @return existing id to reuse, {@link Long#MIN_VALUE} when the row conflicts with a stored region
     * and must be skipped, or null to keep scanning / insert.
     */
    private Long findRegionIdInMap(Map<String, Map<String, Object>> regions, RegionRequest request, int rowNum) {
        if (!request.isCommunity()) {
            return findRegionIdByName(regions, request.regionName());
        }
        Long nameMatchBlankCodeId = null;
        for (Map.Entry<String, Map<String, Object>> entry : regions.entrySet()) {
            Map<String, Object> regionInfo = entry.getValue();
            if (regionInfo == null) {
                continue;
            }
            Long definitiveMatch = matchRegionByCode(entry.getKey(), regionInfo, request, rowNum);
            if (definitiveMatch != null) {
                return definitiveMatch;
            }
            if (entry.getKey().equalsIgnoreCase(request.regionName())) {
                // same name, stored code blank: reuse it unless a later entry matches on code
                nameMatchBlankCodeId = (Long) regionInfo.get(Constants.ID);
            }
        }
        return nameMatchBlankCodeId;
    }

    /**
     * @return the id of the entry whose code matches the sheet, {@link Long#MIN_VALUE} when the row conflicts
     * with it (name or code), or null when this entry neither matches nor conflicts
     */
    private Long matchRegionByCode(String existingRegionName, Map<String, Object> regionInfo, RegionRequest request,
            int rowNum) {
        boolean isDistrict = request.regionType().equals(AdminConstants.KEY_DISTRICT_NAME);
        String regionCode = request.regionCode();
        String existingRegionCode = String.valueOf(regionInfo.get(FieldConstants.CODE));
        boolean codesMatch = isDistrict
                ? sameDistrictCode(existingRegionCode, regionCode)
                : existingRegionCode.equals(normalizeRegionCode(regionCode));
        if (codesMatch && StringUtils.isNotBlank(existingRegionCode)) {
            String label = isDistrict ? LABEL_DISTRICT : LABEL_CHIEFDOM;
            return nameConflictsOnCodeMatch(existingRegionName, request.regionName(), rowNum, label, regionCode)
                    ? Long.MIN_VALUE
                    : (Long) regionInfo.get(Constants.ID);
        }
        if (existingRegionName.equalsIgnoreCase(request.regionName()) && !isBlankStoredValue(existingRegionCode)
                && !codesMatch) {
            recordCodeConflict(rowNum, request.regionType(), regionCode, existingRegionCode, request.regionName());
            return Long.MIN_VALUE;
        }
        return null;
    }

    private static Long findRegionIdByName(Map<String, Map<String, Object>> regions, String regionName) {
        for (Map.Entry<String, Map<String, Object>> entry : regions.entrySet()) {
            Map<String, Object> regionInfo = entry.getValue();
            if (regionInfo != null && entry.getKey().equalsIgnoreCase(regionName)) {
                return (Long) regionInfo.get(Constants.ID);
            }
        }
        return null;
    }

    private Long findExistingRegionInDb(RegionRequest request, Map<String, Map<String, Object>> regions,
            UploadStats stats, int rowNum) {
        String regionName = request.regionName();
        String regionCode = request.regionCode();
        Map<String, Map<String, Map<String, Object>>> regionMap = request.regionMap();
        String parentName = request.parentName();
        if (request.regionType().equals(AdminConstants.KEY_DISTRICT_NAME)) {
            District byCode = districtRepository.findByNumericCodeAndIsDeletedFalse(regionCode);
            if (byCode != null) {
                if (!registerExistingDistrictWithoutRenaming(byCode, regionName, regionCode, regions, regionMap,
                        parentName, rowNum)) {
                    return Long.MIN_VALUE;
                }
                markMatched(stats);
                return byCode.getId();
            }
            District byName = districtRepository.findByNameIgnoreCaseAndCountryIdAndIsDeletedFalse(regionName,
                    request.countryId());
            if (byName != null) {
                if (StringUtils.isNotBlank(byName.getCode()) && !sameDistrictCode(byName.getCode(), regionCode)) {
                    recordCodeConflict(rowNum, LABEL_DISTRICT, regionCode, byName.getCode(), regionName);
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
        Chiefdom byCode = chiefdomRepository.findByCodeAndDistrictIdAndIsDeletedFalse(regionCode, request.parentId());
        if (byCode != null) {
            if (nameConflictsOnCodeMatch(byCode.getName(), regionName, rowNum, LABEL_CHIEFDOM, regionCode)) {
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
        Chiefdom byName = chiefdomRepository.findByNameIgnoreCaseAndDistrictIdAndIsDeletedFalse(regionName,
                request.parentId());
        if (byName != null) {
            if (StringUtils.isNotBlank(byName.getCode()) && !byName.getCode().equals(regionCode)) {
                recordCodeConflict(rowNum, LABEL_CHIEFDOM, regionCode, byName.getCode(), regionName);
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
        if (nameConflictsOnCodeMatch(district.getName(), regionName, rowNum, LABEL_DISTRICT,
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

    private Long insertRegion(RegionRequest request, Long parentTenantId, UploadStats stats, int rowNum) {
        Organization org = createTenant(request.regionType(), parentTenantId, request.regionName());
        try {
            return request.regionType().equals(AdminConstants.KEY_DISTRICT_NAME)
                    ? insertDistrict(org, request, stats, rowNum)
                    : insertChiefdom(org, request, stats, rowNum);
        } catch (DataIntegrityViolationException ex) {
            discardOrphanOrganization(org);
            throw ex;
        }
    }

    private Long insertDistrict(Organization org, RegionRequest request, UploadStats stats, int rowNum) {
        String regionName = request.regionName();
        String regionCode = request.regionCode();
        District savedDistrict = saveNewDistrictCatchingCodeConflict(
                request.isCommunity()
                        ? new District(regionName, regionCode, request.countryId(), org.getId())
                        : new District(regionName, request.countryId(), org.getId()),
                regionCode, regionName);
        if (savedDistrict == null) {
            return reuseRacedDistrict(org, regionName, regionCode, stats, rowNum);
        }
        updateOrganization(org, savedDistrict.getId());
        markCreated(stats);
        return savedDistrict.getId();
    }

    /**
     * A concurrent upload won the unique-index race for this district: reuse the stored district when the
     * names agree, otherwise report the row and drop the organization created for the failed insert.
     *
     * @return the stored district id, or null when the row is skipped
     */
    private Long reuseRacedDistrict(Organization org, String districtName, String districtCode, UploadStats stats,
            int rowNum) {
        District existing = StringUtils.isNotBlank(districtCode)
                ? districtRepository.findByNumericCodeAndIsDeletedFalse(districtCode) : null;
        if (existing == null) {
            discardOrphanOrganization(org);
            recordCodeAlreadyExists(rowNum, LABEL_DISTRICT, districtCode);
            return null;
        }
        if (nameConflictsOnCodeMatch(existing.getName(), districtName, rowNum, LABEL_DISTRICT, districtCode)) {
            discardOrphanOrganization(org);
            return null;
        }
        reuseExistingTenant(org, existing.getId(), existing.getTenantId());
        markMatched(stats);
        return existing.getId();
    }

    private Long insertChiefdom(Organization org, RegionRequest request, UploadStats stats, int rowNum) {
        String regionName = request.regionName();
        String regionCode = request.regionCode();
        Long parentId = request.parentId();
        Long regionId = saveNewChiefdomCatchingCodeConflict(
                request.isCommunity()
                        ? new Chiefdom(regionName, regionCode, request.countryId(), parentId, org.getId())
                        : new Chiefdom(regionName, request.countryId(), parentId, org.getId()));
        if (regionId == null) {
            Chiefdom existing = chiefdomRepository.findByCodeAndDistrictIdAndIsDeletedFalse(regionCode, parentId);
            if (existing != null && !nameConflictsOnCodeMatch(existing.getName(), regionName, rowNum,
                    LABEL_CHIEFDOM, regionCode)) {
                reuseExistingTenant(org, existing.getId(), existing.getTenantId());
                markMatched(stats);
                return existing.getId();
            }
            discardOrphanOrganization(org);
            return null;
        }
        updateOrganization(org, regionId);
        markCreated(stats);
        return regionId;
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
            return handleRegion(new RegionRequest(AdminConstants.KEY_DISTRICT_NAME, request.countryName(),
                    request.districtName(), request.districtCode(), request.countryId(), request.countryDistrict(),
                    request.isCommunity(), request.countryId()), stats, rowNum);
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
            Map<String, Object> info = entry.getValue();
            if (info != null && entry.getKey().equalsIgnoreCase(districtKey)) {
                return attachDivisionIfMissing(request, (Long) info.get(FieldConstants.ID));
            }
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
            if (info == null || !sameDistrictCode(String.valueOf(info.get(FieldConstants.CODE)),
                    request.districtCode())) {
                continue;
            }
            if (nameConflictsOnCodeMatch(entry.getKey(), request.districtName(), rowNum,
                    LABEL_DISTRICT, request.districtCode())) {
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
                LABEL_DISTRICT, request.districtCode())) {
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
            if (!sameDistrictCode(existingCode, requestCode)) {
                recordCodeConflict(rowNum, LABEL_DISTRICT, requestCode, existingCode, districtKey);
                return true;
            }
        }
        return false;
    }

    private Long createDistrictWithDivision(HandleDistrictRequest request, UploadStats stats, int rowNum) {
        if (request.isCommunity() && StringUtils.isNotBlank(request.districtCode())) {
            District existing = districtRepository.findByNumericCodeAndIsDeletedFalse(request.districtCode());
            if (existing != null) {
                return reuseDistrictWithSameCode(existing, request, stats, rowNum);
            }
        }
        Long parentTenantId = resolveDistrictParentTenantId(request, request.countryName().toLowerCase());
        Organization org = createTenant(AdminConstants.KEY_DISTRICT_NAME, parentTenantId, request.districtName());
        District district = request.isCommunity()
                ? new District(request.districtName(), request.districtCode(), request.countryId(),
                        request.divisionId(), org.getId())
                : new District(request.districtName(), request.countryId(), request.divisionId(), org.getId());
        district = saveNewDistrictCatchingCodeConflict(district, request.districtCode(), request.districtName());
        if (district == null) {
            return reuseRacedDistrict(org, request.districtName(), request.districtCode(), stats, rowNum);
        }
        updateOrganization(org, district.getId());
        registerCreatedDistrictInMaps(request, district.getId(), parentTenantId);
        markCreated(stats);
        return district.getId();
    }

    /**
     * Reuses the stored district that already carries the sheet's code: fills a blank name / division and
     * registers it in the upload maps.
     *
     * @return the stored district id, or null when its name conflicts with the sheet and the row is skipped
     */
    private Long reuseDistrictWithSameCode(District existing, HandleDistrictRequest request, UploadStats stats,
            int rowNum) {
        if (nameConflictsOnCodeMatch(existing.getName(), request.districtName(), rowNum,
                LABEL_DISTRICT, request.districtCode())) {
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

    private Long saveNewChiefdomCatchingCodeConflict(Chiefdom chiefdom) {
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
        recordIssue(rowNum, entityLabel + MSG_CODE_QUOTE + code + MSG_ALREADY_EXISTS_AS + storedName + "'");
        return true;
    }

    private static void recordCodeConflict(int rowNum, String label, String sheetCode, String storedCode,
            String name) {
        recordIssue(rowNum, label + MSG_CODE_QUOTE + sheetCode + MSG_CONFLICTS_WITH_STORED_CODE + storedCode
                + MSG_FOR + name);
    }

    private static void recordCodeAlreadyExists(int rowNum, String label, String code) {
        recordIssue(rowNum, label + MSG_CODE_QUOTE + code + MSG_ALREADY_EXISTS);
    }

    private static boolean isUniqueIndexViolation(DataIntegrityViolationException ex, String indexName) {
        Throwable cause = ex.getMostSpecificCause();
        String message = cause != null ? String.valueOf(cause.getMessage()) : String.valueOf(ex.getMessage());
        return message.contains(indexName);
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
     * @param request the chiefdom (name and code) with its district (name and id), the existing-chiefdom map,
     *                the community flag and the country id
     * @param stats   upload counters, may be null
     * @param rowNum  sheet row for log messages
     * @return The ID of the processed or newly created chiefdom, or null if a duplicate was found
     */
    private Long handleChiefdom(RegionRequest request, UploadStats stats, int rowNum) {
        if (request.isCommunity() && StringUtils.isNotBlank(request.regionCode()) && stats != null
                && !stats.claimParentCode("chiefdom|" + request.parentId() + "|" + request.regionCode(),
                        request.regionName())) {
            recordIssue(rowNum, "duplicate chiefdom code '" + request.regionCode()
                    + "' under the same district with a different name");
            return null;
        }
        return handleRegion(request, stats, rowNum);
    }
    /**
     * Resolves or creates a Division for the given country. Used during region upload when Division columns are present.
     * Community identity is {@code (countryId, code)}; unique index {@code division_code_country_active_uidx}
     * is the concurrent-upload backstop.
     *
     * @param request the country name and id, the division name and code (code may be blank), the
     *                country -> division name -> division info (id, code, parentTenantId, divisionTenantId) map
     *                and whether community hierarchy is used
     * @param stats   upload counters, may be null
     * @param rowNum  sheet row for log messages
     * @return the division id, or null if divisionName is blank or the row is skipped
     */
    private Long handleDivision(DivisionRequest request, UploadStats stats, int rowNum) {
        String divisionName = request.divisionName();
        String divisionCode = request.divisionCode();
        if (StringUtils.isBlank(divisionName)) {
            return null;
        }
        String countryKey = request.countryName().toLowerCase();
        String divisionKey = divisionName.toLowerCase();
        Map<String, Map<String, Object>> divisions = request.countryDivision()
                .computeIfAbsent(countryKey, k -> new ConcurrentHashMap<>());
        // Serialize division resolve/create per country to preserve existing uniqueness rules.
        synchronized (divisions) {
            Long existingId = findExistingDivisionInMap(countryKey, divisionKey, divisionCode,
                    request.countryDivision(), request.isCommunity(), rowNum);
            if (existingId != null) {
                if (existingId == Long.MIN_VALUE) {
                    return null;
                }
                markMatched(stats);
                return existingId;
            }
            if (request.isCommunity() && StringUtils.isNotBlank(divisionCode)) {
                Division byCode = divisionRepository.findByCountryIdAndCodeAndIsDeletedFalseAndIsActiveTrue(
                        request.countryId(), normalizeRegionCode(divisionCode));
                if (byCode != null) {
                    return reuseDivisionWithSameCode(byCode, request, countryKey, divisionKey, stats, rowNum);
                }
            }
            Division existing = divisionRepository.findByCountryIdAndNameIgnoreCaseAndIsDeletedFalseAndIsActiveTrue(
                    request.countryId(), divisionName);
            if (existing != null) {
                return reuseDivisionWithSameName(existing, request, countryKey, divisionKey, stats, rowNum);
            }
            return createDivision(request, countryKey, divisionKey, stats, rowNum);
        }
    }

    /**
     * Reuses the stored division that already carries the sheet's code: fills a blank name and registers it
     * in the upload map.
     *
     * @return the stored division id, or null when its name conflicts with the sheet and the row is skipped
     */
    private Long reuseDivisionWithSameCode(Division byCode, DivisionRequest request, String countryKey,
            String divisionKey, UploadStats stats, int rowNum) {
        if (nameConflictsOnCodeMatch(byCode.getName(), request.divisionName(), rowNum, LABEL_DIVISION,
                request.divisionCode())) {
            return null;
        }
        Division stored = byCode;
        if (isBlankStoredValue(stored.getName()) && StringUtils.isNotBlank(request.divisionName())) {
            stored.setName(request.divisionName());
            stored = divisionRepository.save(stored);
        }
        markMatched(stats);
        String mapKey = !isBlankStoredValue(stored.getName()) ? stored.getName().toLowerCase() : divisionKey;
        return registerExistingDivisionFromDb(stored, countryKey, mapKey,
                normalizeRegionCode(stored.getCode()), request.countryId(), request.countryDivision());
    }

    /**
     * Reuses the stored division with the sheet's name: a different non-blank stored code is a conflict, a
     * blank one is filled from the sheet.
     *
     * @return the stored division id, or null when the row is skipped
     */
    private Long reuseDivisionWithSameName(Division existing, DivisionRequest request, String countryKey,
            String divisionKey, UploadStats stats, int rowNum) {
        String divisionCode = request.divisionCode();
        boolean sheetHasCode = request.isCommunity() && StringUtils.isNotBlank(divisionCode);
        if (sheetHasCode && !isBlankStoredValue(existing.getCode())
                && !existing.getCode().equals(normalizeRegionCode(divisionCode))) {
            recordCodeConflict(rowNum, LABEL_DIVISION, divisionCode, existing.getCode(), request.divisionName());
            return null;
        }
        Division stored = existing;
        if (sheetHasCode && isBlankStoredValue(stored.getCode())) {
            stored.setCode(normalizeRegionCode(divisionCode));
            stored = divisionRepository.save(stored);
        }
        markMatched(stats);
        return registerExistingDivisionFromDb(stored, countryKey, divisionKey,
                normalizeRegionCode(stored.getCode()), request.countryId(), request.countryDivision());
    }

    private Long createDivision(DivisionRequest request, String countryKey, String divisionKey, UploadStats stats,
            int rowNum) {
        String divisionCode = request.divisionCode();
        Long createdId = createAndRegisterDivision(countryKey, divisionKey, request.divisionName(), divisionCode,
                request.countryId(), request.countryDivision(), request.isCommunity());
        if (createdId != null) {
            markCreated(stats);
            return createdId;
        }
        Division raced = StringUtils.isNotBlank(divisionCode)
                ? divisionRepository.findByCountryIdAndCodeAndIsDeletedFalseAndIsActiveTrue(
                        request.countryId(), normalizeRegionCode(divisionCode)) : null;
        if (raced == null) {
            recordCodeAlreadyExists(rowNum, LABEL_DIVISION, divisionCode);
            return null;
        }
        if (nameConflictsOnCodeMatch(raced.getName(), request.divisionName(), rowNum, LABEL_DIVISION,
                divisionCode)) {
            return null;
        }
        markMatched(stats);
        String mapKey = !isBlankStoredValue(raced.getName()) ? raced.getName().toLowerCase() : divisionKey;
        return registerExistingDivisionFromDb(raced, countryKey, mapKey,
                normalizeRegionCode(raced.getCode()), request.countryId(), request.countryDivision());
    }
    private Long findExistingDivisionInMap(String countryKey, String divisionKey, String divisionCode,
            Map<String, Map<String, Map<String, Object>>> countryDivision, boolean isCommunity, int rowNum) {
        Map<String, Map<String, Object>> divisions = countryDivision.get(countryKey);
        if (divisions == null) {
            return null;
        }
        String sheetCode = normalizeRegionCode(divisionCode);
        for (Map.Entry<String, Map<String, Object>> entry : divisions.entrySet()) {
            Map<String, Object> info = entry.getValue();
            if (info == null) {
                continue;
            }
            Long match = isCommunity
                    ? matchCommunityDivision(entry.getKey(), info, divisionKey, divisionCode, sheetCode, rowNum)
                    : matchDivisionByName(entry.getKey(), info, divisionKey);
            if (match != null) {
                return match;
            }
        }
        return null;
    }

    private static Long matchDivisionByName(String existingName, Map<String, Object> info, String divisionKey) {
        return existingName.equalsIgnoreCase(divisionKey) ? (Long) info.get(FieldConstants.ID) : null;
    }

    /**
     * @return the matching division id, {@link Long#MIN_VALUE} when the sheet conflicts with it, or null when
     * this entry does not match
     */
    private Long matchCommunityDivision(String existingName, Map<String, Object> info, String divisionKey,
            String divisionCode, String sheetCode, int rowNum) {
        String existingCode = String.valueOf(info.get(FieldConstants.CODE));
        if (StringUtils.isNotBlank(existingCode) && existingCode.equals(sheetCode)) {
            return nameConflictsOnCodeMatch(existingName, divisionKey, rowNum, LABEL_DIVISION, divisionCode)
                    ? Long.MIN_VALUE
                    : (Long) info.get(FieldConstants.ID);
        }
        if (!existingName.equalsIgnoreCase(divisionKey)) {
            return null;
        }
        if (!isBlankStoredValue(existingCode) && StringUtils.isNotBlank(sheetCode)
                && !existingCode.equals(sheetCode)) {
            recordCodeConflict(rowNum, LABEL_DIVISION, divisionCode, existingCode, divisionKey);
            return Long.MIN_VALUE;
        }
        return (Long) info.get(FieldConstants.ID);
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
     * @param request the village (name and code) with its district, chiefdom and country, the
     *                existing-village map and whether the operation is for a community-based application
     * @param stats   upload counters, may be null
     * @param rowNum  sheet row for log messages, or -1 when the call does not come from an upload row
     * @return The ID of the village (newly created or existing), or null when the row is skipped.
     */
    private Long handleVillage(HandleVillageRequest request, UploadStats stats, int rowNum) {
        String villageCode = request.villageCode() != null ? request.villageCode().trim() : request.villageCode();
        if (isDuplicateVillageCodeInFile(request, villageCode, stats, rowNum)) {
            return null;
        }
        Map<String, Map<String, Object>> villages = request.chiefdomVillage()
                .computeIfAbsent(request.districtName().toLowerCase() + "|" + request.chiefdomName().toLowerCase(),
                        k -> new ConcurrentHashMap<>());
        synchronized (villages) {
            Long existingVillageId = findDuplicateVillage(villages, request, rowNum);
            if (existingVillageId != null) {
                return reuseDuplicateVillage(existingVillageId, villageCode, request, stats, rowNum);
            }
            if (request.isCommunity() && StringUtils.isNotBlank(villageCode)) {
                Village byCode = villageRepository.findByCodeAndChiefdomIdAndIsDeletedFalse(villageCode, request.chiefdomId());
                if (byCode != null) {
                    return reuseVillageWithSameCode(byCode, request, villageCode, villages, stats, rowNum);
                }
                Village byName = villageRepository.findByNameIgnoreCaseAndChiefdomIdAndIsDeletedFalse(
                        request.villageName(), request.chiefdomId());
                if (byName != null) {
                    return reuseVillageWithSameName(byName, request, villageCode, villages, stats, rowNum);
                }
            }
            return createVillage(request, villageCode, villages, stats, rowNum);
        }
    }

    /** @return true (after recording the issue) when another row of this file used the code under a different name */
    private boolean isDuplicateVillageCodeInFile(HandleVillageRequest request, String villageCode, UploadStats stats,
            int rowNum) {
        if (request.isCommunity() && StringUtils.isNotBlank(villageCode) && stats != null
                && !stats.claimParentCode("village|" + request.chiefdomId() + "|" + villageCode,
                        request.villageName())) {
            recordIssue(rowNum, "duplicate village code '" + villageCode
                    + "' under the same chiefdom with a different name");
            return true;
        }
        return false;
    }

    /** @return the already-registered village id, or null when the row is skipped */
    private Long reuseDuplicateVillage(Long existingVillageId, String villageCode, HandleVillageRequest request,
            UploadStats stats, int rowNum) {
        if (existingVillageId == Long.MIN_VALUE
                || !persistVillageCodeIfNeeded(existingVillageId, villageCode, request.villageName(), rowNum)) {
            return null;
        }
        markMatched(stats);
        return existingVillageId;
    }

    /** @return the stored village id, or null when its name conflicts with the sheet and the row is skipped */
    private Long reuseVillageWithSameCode(Village byCode, HandleVillageRequest request, String villageCode,
            Map<String, Map<String, Object>> villages, UploadStats stats, int rowNum) {
        if (nameConflictsOnCodeMatch(byCode.getName(), request.villageName(), rowNum, LABEL_VILLAGE, villageCode)) {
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

    /** @return the stored village id, or null when its code conflicts with the sheet and the row is skipped */
    private Long reuseVillageWithSameName(Village byName, HandleVillageRequest request, String villageCode,
            Map<String, Map<String, Object>> villages, UploadStats stats, int rowNum) {
        if (StringUtils.isNotBlank(byName.getCode()) && !byName.getCode().equals(villageCode)) {
            recordCodeConflict(rowNum, LABEL_VILLAGE, villageCode, byName.getCode(), request.villageName());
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

    private Long createVillage(HandleVillageRequest request, String villageCode,
            Map<String, Map<String, Object>> villages, UploadStats stats, int rowNum) {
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
                return reuseVillageRacedOnCode(request, villageCode, stats, rowNum, ex);
            }
            throw ex;
        }
    }

    /** @return the stored village id; null when the stored village has a different name, or rethrows when none is found */
    private Long reuseVillageRacedOnCode(HandleVillageRequest request, String villageCode, UploadStats stats,
            int rowNum, DataIntegrityViolationException ex) {
        Village existing = villageRepository.findByCodeAndChiefdomIdAndIsDeletedFalse(villageCode,
                request.chiefdomId());
        if (existing == null) {
            throw ex;
        }
        if (nameConflictsOnCodeMatch(existing.getName(), request.villageName(), rowNum, LABEL_VILLAGE, villageCode)) {
            return null;
        }
        markMatched(stats);
        return existing.getId();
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
            recordCodeConflict(rowNum, LABEL_VILLAGE, villageCode, village.getCode(), villageName);
            return false;
        }
        return true;
    }

    private Long findDuplicateVillage(Map<String, Map<String, Object>> villages, HandleVillageRequest request,
            int rowNum) {
        String sheetCode = request.villageCode() != null ? request.villageCode().trim() : request.villageCode();
        for (Map.Entry<String, Map<String, Object>> entry : villages.entrySet()) {
            Map<String, Object> villageInfo = entry.getValue();
            Long match = villageInfo == null ? null
                    : matchDuplicateVillage(entry.getKey(), villageInfo, request, sheetCode, rowNum);
            if (match != null) {
                return match;
            }
        }
        return null;
    }

    /**
     * @return the id of the already-registered village the row duplicates, {@link Long#MIN_VALUE} when the row
     * conflicts with it, or null when this entry does not match
     */
    private Long matchDuplicateVillage(String existingVillageName, Map<String, Object> villageInfo,
            HandleVillageRequest request, String sheetCode, int rowNum) {
        boolean sameName = existingVillageName.equalsIgnoreCase(request.villageName());
        if (!request.isCommunity()) {
            return sameName ? duplicateVillageId(villageInfo, request) : null;
        }
        String existingVillageCode = String.valueOf(villageInfo.get(FieldConstants.CODE));
        boolean codesMatch = StringUtils.isNotBlank(existingVillageCode) && StringUtils.isNotBlank(sheetCode)
                && existingVillageCode.equals(sheetCode);
        if (codesMatch) {
            return nameConflictsOnCodeMatch(existingVillageName, request.villageName(), rowNum, LABEL_VILLAGE,
                    sheetCode) ? Long.MIN_VALUE : duplicateVillageId(villageInfo, request);
        }
        if (!sameName) {
            return null;
        }
        if (!isBlankStoredValue(existingVillageCode) && StringUtils.isNotBlank(sheetCode)
                && !existingVillageCode.equals(sheetCode)) {
            recordCodeConflict(rowNum, LABEL_VILLAGE, sheetCode, existingVillageCode, request.villageName());
            return Long.MIN_VALUE;
        }
        return duplicateVillageId(villageInfo, request);
    }

    private static Long duplicateVillageId(Map<String, Object> villageInfo, HandleVillageRequest request) {
        Logger.logInfo(MSG_SKIP_DUPLICATE_VILLAGE + request.chiefdomName() + " | " + request.villageName());
        return Long.valueOf(String.valueOf(villageInfo.get(FieldConstants.ID)));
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
     * @param request the parent village (name and id), the sub-village name and code (required; blank or
     *                invalid skips the row), the country, district and chiefdom ids, and the per-upload
     *                villageId -> mutex map (must not be shared across concurrent uploads)
     * @param stats   upload counters, may be null
     * @param rowNum  sheet row for log messages, or -1 when the call does not come from an upload row
     */
    private void handleSubVillage(HandleSubVillageRequest request, UploadStats stats, int rowNum) {
        String subVillageName = request.subVillageName();
        Long villageId = request.villageId();
        if (StringUtils.isEmpty(subVillageName) || Objects.isNull(villageId)) {
            Logger.logWarn("Skipping sub village creation: subVillageName or villageId is empty/null");
            return;
        }
        String trimmedCode = resolveSubVillageCode(request, rowNum);
        if (trimmedCode == null) {
            return;
        }
        if (stats != null && !stats.claimParentCode("subVillage|" + villageId + "|" + trimmedCode, subVillageName)) {
            recordIssue(rowNum, "duplicate sub-village code '" + trimmedCode
                    + "' under village '" + request.villageName() + "' with a different name");
            return;
        }

        Object lock = request.subVillageLocks().computeIfAbsent(villageId, id -> new Object());
        synchronized (lock) {
            SubVillage byCode = subVillageRepository.findByCodeAndVillageIdAndIsDeletedFalse(trimmedCode, villageId);
            if (byCode != null) {
                reuseSubVillageWithSameCode(byCode, subVillageName, trimmedCode, stats, rowNum);
                return;
            }
            SubVillage byName = subVillageRepository.findByNameIgnoreCaseAndVillageIdAndIsDeletedFalse(
                    subVillageName.strip(), villageId);
            if (byName != null) {
                reuseSubVillageWithSameName(byName, subVillageName, trimmedCode, stats, rowNum);
                return;
            }
            if (subVillageService.isCodeExists(trimmedCode, villageId)) {
                markMatched(stats);
                return;
            }
            createSubVillage(request, trimmedCode, stats);
        }
    }

    /** @return the trimmed sub-village code, or null (after logging) when it is blank or invalid and the row is skipped */
    private String resolveSubVillageCode(HandleSubVillageRequest request, int rowNum) {
        String subVillageCode = request.subVillageCode();
        String trimmedCode = StringUtils.isNotBlank(subVillageCode) ? subVillageCode.trim() : null;
        if (StringUtils.isBlank(trimmedCode)) {
            recordIssue(rowNum, "blank sub-village code for '" + request.subVillageName() + "' in village "
                    + request.villageName());
            Logger.logWarn("Skipping sub village: blank code for " + request.subVillageName());
            return null;
        }
        if (!subVillageService.isValidSubVillageCode(trimmedCode)) {
            recordIssue(rowNum, "invalid sub-village code '" + trimmedCode + "' for '"
                    + request.subVillageName() + "'");
            Logger.logWarn("Skipping sub village: invalid code " + trimmedCode);
            return null;
        }
        return trimmedCode;
    }

    private void reuseSubVillageWithSameCode(SubVillage byCode, String subVillageName, String trimmedCode,
            UploadStats stats, int rowNum) {
        if (nameConflictsOnCodeMatch(byCode.getName(), subVillageName, rowNum, LABEL_SUB_VILLAGE_SPACED, trimmedCode)) {
            return;
        }
        if (isBlankStoredValue(byCode.getName()) && StringUtils.isNotBlank(subVillageName)) {
            byCode.setName(subVillageName);
            subVillageRepository.save(byCode);
        }
        markMatched(stats);
    }

    private void reuseSubVillageWithSameName(SubVillage byName, String subVillageName, String trimmedCode,
            UploadStats stats, int rowNum) {
        if (StringUtils.isNotBlank(byName.getCode()) && !byName.getCode().equals(trimmedCode)) {
            recordCodeConflict(rowNum, LABEL_SUB_VILLAGE, trimmedCode, byName.getCode(), subVillageName);
            return;
        }
        if (isBlankStoredValue(byName.getCode())) {
            byName.setCode(trimmedCode);
            subVillageRepository.save(byName);
        }
        markMatched(stats);
    }

    private void createSubVillage(HandleSubVillageRequest request, String trimmedCode, UploadStats stats) {
        try {
            SubVillage subVillage = new SubVillage(request.subVillageName(), trimmedCode, null, request.villageId(),
                    request.countryId(), request.districtId(), request.chiefdomId());
            subVillage.setActive(true);
            subVillage.setDeleted(false);
            subVillageRepository.save(subVillage);
            markCreated(stats);
            Logger.logInfo("Created sub village: " + request.subVillageName() + " with code: " + trimmedCode
                    + " for village: " + request.villageName());
        } catch (DataIntegrityViolationException ex) {
            if (!isUniqueIndexViolation(ex, IDX_SUB_VILLAGE_CODE_VILLAGE)) {
                throw ex;
            }
            markMatched(stats);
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
    private void updateCountryRegionCodeFromUpload(Long countryId, String countryName, String countryCode, int rowNum,
            Set<String> syncedCountryCodes) {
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
        String syncKey = countryId + AdminConstants.KEY_DELIMITER + countryCode;
        if (syncedCountryCodes.contains(syncKey)) {
            return;
        }
        String existingRegionCode = countryRepository.getRegionCodeByCountryId(countryId);
        if (StringUtils.isBlank(existingRegionCode)) {
            int updatedRows = countryRepository.updateRegionCodeIfBlank(countryId, countryCode);
            if (updatedRows > 0) {
                syncedCountryCodes.add(syncKey);
                Logger.logInfo("Updated country region_code from upload for countryId: " + countryId + ", code: " + countryCode);
            } else {
                Logger.logWarn("Unable to update country region_code from upload for countryId: " + countryId);
            }
            return;
        }
        syncedCountryCodes.add(syncKey);
        if (!StringUtils.equalsIgnoreCase(existingRegionCode, countryCode)) {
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
        return StringUtils.isNotBlank(districtCode) && districtCode.matches("^[1-9]\\d*$");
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
        } catch (NumberFormatException _) {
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
    private Map<String, String> validateSheetHeadersAndGetHeaderLabels(List<String> header, Long countryId, boolean isCommunity) {
        Map<String, Object> displayValues = Objects.nonNull(countryId) ? getDisplayValuesForCountry(countryId) : Map.of();
        boolean useDisplayValues = !displayValues.isEmpty()
                && validateHeadersAgainstDisplayValuesWithMap(header, displayValues, isCommunity);

        if (useDisplayValues) {
            return buildHeaderLabelsFromDisplayValues(displayValues, isCommunity);
        }
        validateFixedSheetHeaders(header, isCommunity);
        return Map.of();
    }

    private void validateFixedSheetHeaders(List<String> header, boolean isCommunity) {
        if (isCommunity) {
            Set<String> requiredHeaders = Set.of(
                    AdminConstants.COUNTRY, AdminConstants.COUNTRY_CODE, AdminConstants.DISTRICT, AdminConstants.DISTRICT_CODE,
                    AdminConstants.CHIEFDOM, AdminConstants.CHIEFDOM_CODE, AdminConstants.VILLAGE, AdminConstants.VILLAGE_CODE,
                    AdminConstants.SUB_VILLAGE
            );
            validateHeaders(header, requiredHeaders, AdminConstants.TEN);
        } else {
            Set<String> requiredHeaders = Set.of(
                    AdminConstants.COUNTRY, AdminConstants.COUNTY, AdminConstants.SUB_COUNTY, AdminConstants.VILLAGE
            );
            validateHeaders(header, requiredHeaders, AdminConstants.FOUR);
        }
    }

    /**
     * Validates that all required display-value "s" labels are present in the sheet headers. Throws if invalid.
     */
    @SuppressWarnings("unchecked")
    private boolean validateHeadersAgainstDisplayValuesWithMap(List<String> header, Map<String, Object> displayValues,
            boolean isCommunity) {
        List<String> requiredLabels = collectRequiredDisplayLabels(displayValues, isCommunity);
        if (requiredLabels.isEmpty()) {
            return false;
        }
        Set<String> headersFound = collectSheetHeaderLabels(header);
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

    private Set<String> collectSheetHeaderLabels(List<String> header) {
        if (Objects.isNull(header)) {
            throw new DataNotFoundException(10003, AdminConstants.INVALID_HIERARCHY_MESSAGE);
        }
        Set<String> headersFound = new HashSet<>();
        for (String cell : header) {
            String v = cell.trim().toLowerCase();
            if (!v.isEmpty()) {
                headersFound.add(v);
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
        } catch (BadRequestException | DataNotFoundException _) {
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
     * <p>
     * This method is used to validate the headers in sheet and its count.
     * </p>
     *
     * @param header The cells of the first row of the sheet, or {@code null} when the sheet has no header row.
     * @param requiredHeaders The set of required header names (case-insensitive). All must be present.
     * @param expectedHeaderCount The expected number of headers (including optional ones).
     * @throws DataNotFoundException throws when the header row is not found or does not match the expected headers.
     */
    private void validateHeaders(List<String> header, Set<String> requiredHeaders, int expectedHeaderCount) throws DataNotFoundException {
        if (Objects.isNull(header)) {
            Logger.logError("Header row is null or missing in Excel file");
            throw new DataNotFoundException(10003, AdminConstants.INVALID_HIERARCHY_MESSAGE);
        }
        Set<String> headersFound = new HashSet<>();
        int headerCount = AdminConstants.ZERO;
        for (String cell : header) {
            String cellValue = cell.trim().toLowerCase();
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
        List<Map<String, Object>> regionDetails = getScopedRegionDetailsForDownload(countryId, searchTerm,
                divisionIds, districtIds, chiefdomIds, villageIds);

        // Streaming workbook: only the last DOWNLOAD_ROW_ACCESS_WINDOW_SIZE rows are kept in memory, older rows are
        // flushed to a temp file. Strings are written inline (no shared-strings table, which would stay in heap).
        // The export only appends rows in order and never reads cells back, so it needs no random row access.
        SXSSFWorkbook workbook = new SXSSFWorkbook(AdminConstants.DOWNLOAD_ROW_ACCESS_WINDOW_SIZE);
        try (ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream()) {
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
            // POI's streaming writer produces a zip layout strict readers (e.g. LibreOffice) reject; see the class doc
            return OoxmlZipRepacker.repack(byteArrayOutputStream.toByteArray());

        } catch (IOException _) {
            throw new SpiceValidation(10004);
        } finally {
            disposeWorkbook(workbook);
        }
    }

    /**
     * Deletes the temp files behind a streaming workbook and releases it. Always runs, including when row population
     * or writing fails; cleanup problems are logged and never mask the original outcome.
     */
    private static void disposeWorkbook(SXSSFWorkbook workbook) {
        try {
            workbook.dispose();
            workbook.close();
        } catch (IOException e) {
            Logger.logWarn("Unable to close region export workbook: " + e.getMessage());
        }
    }

    /**
     * Limits the export to the current user's geo scope, the same scope the {@code /region-details} listing uses
     * (UHIS-3796): a chiefdom-scoped user gets only its upazilas, a District- or Division-scoped user only its
     * districts. Requested filters are intersected with the scope; a user with no access, or filters entirely
     * outside the scope, gets a file with headers and no rows. Unscoped users are unchanged.
     */
    private List<Map<String, Object>> getScopedRegionDetailsForDownload(Long countryId, String searchTerm,
            List<Long> divisionIds, List<Long> districtIds, List<Long> chiefdomIds, List<Long> villageIds) {
        GeoScope geoScope = geoScopeService.resolveForCurrentUser();
        if (Objects.isNull(geoScope) || !geoScope.isGeoScoped()) {
            return getRegionDetailsForDownload(countryId, searchTerm, divisionIds, districtIds, chiefdomIds, villageIds);
        }
        if (geoScope.hasNoAccess()) {
            return List.of();
        }
        if (geoScope.getScopeType() == GeoScope.ScopeType.CHIEFDOM) {
            List<Long> scopedChiefdomIds = intersectWithScope(chiefdomIds, geoScope.getChiefdomIds());
            return scopedChiefdomIds.isEmpty() ? List.of()
                    : getRegionDetailsForDownload(countryId, searchTerm, divisionIds, districtIds, scopedChiefdomIds,
                            villageIds);
        }
        List<Long> scopedDistrictIds = intersectWithScope(districtIds, geoScope.getDistrictIds());
        return scopedDistrictIds.isEmpty() ? List.of()
                : getRegionDetailsForDownload(countryId, searchTerm, divisionIds, scopedDistrictIds, chiefdomIds,
                        villageIds);
    }

    /** The scope ids when nothing was requested, otherwise the requested ids that are in scope (possibly none). */
    private static List<Long> intersectWithScope(List<Long> requestedIds, List<Long> scopeIds) {
        if (Objects.isNull(requestedIds) || requestedIds.isEmpty()) {
            return scopeIds;
        }
        Set<Long> allowed = new HashSet<>(scopeIds);
        return requestedIds.stream().filter(Objects::nonNull).filter(allowed::contains).distinct().toList();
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

    /**
     * {@inheritDoc}
     */
    @Override
    public List<ShasthyaKormiLinkStatusDTO> getShasthyaKormiLinkStatus(List<Long> villageIds) {
        if (villageIds == null || villageIds.isEmpty()) {
            return Collections.emptyList();
        }
        try {
            ResponseEntity<List<ShasthyaKormiLinkStatusDTO>> response = userServiceApiInterface
                    .getShasthyaKormiLinkStatus(CommonUtil.getAuthToken(), CommonUtil.getClient(), villageIds);
            List<ShasthyaKormiLinkStatusDTO> body = response != null ? response.getBody() : null;
            return body != null ? body : Collections.emptyList();
        } catch (Exception e) {
            Logger.logError("getShasthyaKormiLinkStatus: failed to fetch Shastiya Kormis for villageIds="
                    + villageIds + ", error=" + e.getMessage(), e);
            throw e;
        }
    }
}

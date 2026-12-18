package com.mdtlabs.coreplatform.adminservice.service.impl;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.LockSupport;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.modelmapper.ModelMapper;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.multipart.MultipartFile;

import com.zaxxer.hikari.HikariDataSource;

import com.mdtlabs.coreplatform.adminservice.service.geoscope.GeoScopeService;
import com.mdtlabs.coreplatform.adminservice.AdminConstants;
import com.mdtlabs.coreplatform.adminservice.model.dto.RegionUploadResult;
import com.mdtlabs.coreplatform.adminservice.repository.ChiefdomRepository;
import com.mdtlabs.coreplatform.adminservice.repository.CountryRepository;
import com.mdtlabs.coreplatform.adminservice.repository.DistrictRepository;
import com.mdtlabs.coreplatform.adminservice.repository.DivisionRepository;
import com.mdtlabs.coreplatform.adminservice.repository.SubVillageRepository;
import com.mdtlabs.coreplatform.adminservice.repository.VillageRepository;
import com.mdtlabs.coreplatform.adminservice.service.CountryService;
import com.mdtlabs.coreplatform.adminservice.service.SubVillageService;
import com.mdtlabs.coreplatform.adminservice.util.XlsxTestFiles;
import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Chiefdom;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.District;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.SubVillage;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Village;
import com.mdtlabs.coreplatform.commonservice.common.repository.OrganizationRepository;

/**
 * Tests of {@link VillageServiceImpl#uploadRegionFile} for the streaming reader, bounded batching, upload limits,
 * lock and temp-file handling. Workbooks are synthetic and generated in memory.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class VillageServiceImplUploadTest {

    private static final String XLSX_CONTENT_TYPE = AdminConstants.CONTENT_TYPE_XLSX;
    private static final int INVALID_FILE_CODE = 10003;
    private static final String LOCK_PREFIX = "upload:lock:";
    private static final List<String> COMMUNITY = List.of("COMMUNITY");
    private static final String SUB_VILLAGE_NAME = "Sub Village";
    private static final Object[] HEADER = {"country", "country code", "district", "district code", "chiefdom",
            "chiefdom code", "village", "village code", "sub village", "sub village code"};
    private static final int LARGE_ROW_COUNT = 60_000;
    private static final int MATCHES_PER_VALID_ROW = 4;
    // the whole worksheet is scanned before the first batch is dispatched, so a loaded CI agent needs far longer
    // than a developer machine to reach the saturated state; the wait polls, so a fast run does not pay for this
    private static final long SATURATION_TIMEOUT_SECONDS = 90;
    private static final long HOLD_TIMEOUT_SECONDS = 150;
    private static final long POLL_INTERVAL_MILLIS = 10;

    @InjectMocks
    private VillageServiceImpl villageService;

    @Mock
    private GeoScopeService geoScopeService;

    @Mock
    private VillageRepository villageRepository;

    @Mock
    private CountryRepository countryRepository;

    @Mock
    private ChiefdomRepository chiefdomRepository;

    @Mock
    private DistrictRepository districtRepository;

    @Mock
    private DivisionRepository divisionRepository;

    @Mock
    private OrganizationRepository organizationRepository;

    @Mock
    private RedisTemplate<String, Map<Long, List<Long>>> redisTemplate;

    @Mock
    private ModelMapper mapper;

    @Mock(stubOnly = true)
    private SubVillageService subVillageService;

    @Mock(stubOnly = true)
    private SubVillageRepository subVillageRepository;

    @Mock
    private CountryService countryService;

    @Mock
    private StringRedisTemplate stringRedisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    @BeforeEach
    void setUp() {
        when(stringRedisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(true);
        when(stringRedisTemplate.delete(anyString())).thenReturn(true);
        when(stringRedisTemplate.expire(anyString(), any(Duration.class))).thenReturn(true);
        when(subVillageService.isValidSubVillageCode(anyString())).thenReturn(true);
        when(villageRepository.getRegionDetails()).thenReturn(List.of(existingRegion()));
        when(countryRepository.getRegionCodeByCountryId(1L)).thenReturn("SL");
        SubVillage existing = new SubVillage();
        existing.setId(10L);
        existing.setName(SUB_VILLAGE_NAME);
        when(subVillageRepository.findByCodeAndVillageIdAndIsDeletedFalse(anyString(), anyLong())).thenReturn(existing);
    }

    private static Map<String, Object> existingRegion() {
        Map<String, Object> map = new HashMap<>();
        map.put(AdminConstants.KEY_COUNTRY_ID, 1L);
        map.put(AdminConstants.KEY_COUNTRY_NAME, "Sierra Leone");
        map.put(AdminConstants.KEY_COUNTRY_TENANT_ID, 1L);
        map.put(AdminConstants.KEY_DISTRICT_ID, 1L);
        map.put(AdminConstants.KEY_DISTRICT_NAME, "Northern Region");
        map.put(AdminConstants.KEY_DISTRICT_CODE, "5201");
        map.put(AdminConstants.KEY_DISTRICT_TENANT_ID, 2L);
        map.put(AdminConstants.KEY_CHIEFDOM_ID, 1L);
        map.put(AdminConstants.KEY_CHIEFDOM_NAME, "Bombali");
        map.put(AdminConstants.KEY_CHIEFDOM_CODE, "BOM");
        map.put(AdminConstants.KEY_CHIEFDOM_TENANT_ID, 3L);
        map.put(AdminConstants.KEY_VILLAGE_ID, 1L);
        map.put(AdminConstants.KEY_VILLAGE_NAME, "Bolgatanga Regional Hospital");
        map.put(AdminConstants.KEY_VILLAGE_CODE, "V001");
        return map;
    }

    private static Object[] validRow(Object districtCode, String subVillageCode) {
        return new Object[]{"Sierra Leone", "SL", "Northern Region", districtCode, "Bombali", "BOM",
                "Bolgatanga Regional Hospital", "V001", SUB_VILLAGE_NAME, subVillageCode};
    }

    @Test
    void createOwnerOnlyUploadTempFile_isReadableAndWritableByOwnerOnly() throws Exception {
        java.lang.reflect.Method method = VillageServiceImpl.class.getDeclaredMethod("createOwnerOnlyUploadTempFile");
        method.setAccessible(true);
        Path tempFile = (Path) method.invoke(null);
        try {
            assertTrue(tempFile.getFileName().toString().startsWith(AdminConstants.UPLOAD_TEMP_FILE_PREFIX));
            if (tempFile.getFileSystem().supportedFileAttributeViews().contains(AdminConstants.POSIX_FILE_ATTRIBUTE_VIEW)) {
                assertEquals(java.nio.file.attribute.PosixFilePermissions.fromString(AdminConstants.OWNER_ONLY_FILE_PERMISSIONS),
                        Files.getPosixFilePermissions(tempFile));
            }
        } finally {
            Files.deleteIfExists(tempFile);
        }
    }

    private static MultipartFile xlsx(byte[] content) {
        return new MockMultipartFile("file", "region.xlsx", XLSX_CONTENT_TYPE, content);
    }

    private static MultipartFile xlsx(List<Object[]> rows) throws IOException {
        return xlsx(XlsxTestFiles.toBytes(rows));
    }

    private static long uploadTempFileCount() throws IOException {
        try (Stream<Path> files = Files.list(Path.of(System.getProperty("java.io.tmpdir")))) {
            return files.filter(p -> p.getFileName().toString().startsWith(AdminConstants.UPLOAD_TEMP_FILE_PREFIX)).count();
        }
    }

    private void verifyNothingPersisted() {
        verify(districtRepository, never()).save(any(District.class));
        verify(chiefdomRepository, never()).save(any(Chiefdom.class));
        verify(villageRepository, never()).save(any(Village.class));
    }

    // ---- behaviour that must match the previous XSSFWorkbook implementation ----

    @Test
    void upload_smallWorkbookWithSparseBlankAndNumericCells_matchesPreviousResult() throws IOException {
        List<Object[]> rows = List.of(HEADER,
                validRow("5201", "S001"),
                validRow(5201, "S002"),
                new Object[]{"Sierra Leone", "SL", "Northern Region", "5201", "Bombali", "BOM",
                        "Bolgatanga Regional Hospital", null, SUB_VILLAGE_NAME, "S003"},
                new Object[0],
                new Object[]{"Sierra Leone", "SL", "Northern Region", "5201", "  Bombali  ", "BOM",
                        "Bolgatanga Regional Hospital", "V001", SUB_VILLAGE_NAME, "S005"},
                new Object[]{"Sierra Leone", "SL", "Northern Region", "5201", "Bombali", "BOM",
                        "Bolgatanga Regional Hospital", "V001", SUB_VILLAGE_NAME});

        RegionUploadResult result = villageService.uploadRegionFile(xlsx(rows), COMMUNITY, null);

        // rows 1, 2 and 5 match district, chiefdom, village and sub village; the last row has no sub village
        // code (3 matches); the row with a missing village code and the empty row are skipped
        assertEquals(3 * MATCHES_PER_VALID_ROW + 3, result.getMatched());
        assertEquals(0, result.getCreated());
        verifyNothingPersisted();
    }

    @Test
    void upload_invalidDistrictCode_isSkippedWithoutPersisting() throws IOException {
        List<Object[]> rows = List.of(HEADER, validRow("0123", "S001"), validRow("12345", "S002"),
                validRow("12a", "S003"));

        RegionUploadResult result = villageService.uploadRegionFile(xlsx(rows), COMMUNITY, null);

        assertEquals(0, result.getMatched());
        assertEquals(0, result.getCreated());
        verifyNothingPersisted();
    }

    @Test
    void upload_missingRequiredHeader_isRejectedBeforeAnyWrite() throws IOException {
        Object[] headerWithoutVillageCode = {"country", "country code", "district", "district code", "chiefdom",
                "chiefdom code", "village", "sub village"};
        List<Object[]> rows = List.of(headerWithoutVillageCode, validRow("5201", "S001"));
        MultipartFile upload = xlsx(rows);

        DataNotFoundException e = assertThrows(DataNotFoundException.class,
                () -> villageService.uploadRegionFile(upload, COMMUNITY, null));

        assertEquals(INVALID_FILE_CODE, e.getCode());
        verifyNothingPersisted();
        verify(stringRedisTemplate, times(1)).delete(startsWith(LOCK_PREFIX));
    }

    @Test
    void upload_workbookWithoutSheets_isRejected() throws IOException {
        MultipartFile file = xlsx(XlsxTestFiles.workbookWithoutSheets());

        assertThrows(DataNotFoundException.class, () -> villageService.uploadRegionFile(file, COMMUNITY, null));

        verify(villageRepository, never()).getRegionDetails();
        verify(stringRedisTemplate, times(1)).delete(startsWith(LOCK_PREFIX));
    }

    @Test
    void upload_emptySheet_isRejectedAsMissingHeader() throws IOException {
        MultipartFile file = xlsx(List.of());

        DataNotFoundException e = assertThrows(DataNotFoundException.class,
                () -> villageService.uploadRegionFile(file, COMMUNITY, null));

        assertEquals(INVALID_FILE_CODE, e.getCode());
    }

    @Test
    void upload_corruptContent_isRejectedAndLockReleased() throws IOException {
        long tempFilesBefore = uploadTempFileCount();
        MultipartFile corrupt = xlsx("not a workbook".getBytes());

        assertThrows(DataNotFoundException.class, () -> villageService.uploadRegionFile(corrupt, COMMUNITY, null));

        verify(stringRedisTemplate, times(1)).delete(startsWith(LOCK_PREFIX));
        assertEquals(tempFilesBefore, uploadTempFileCount());
    }

    @Test
    void upload_duplicateInFlight_isRejectedWithoutReadingTheFile() throws IOException {
        when(valueOperations.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(false);
        long tempFilesBefore = uploadTempFileCount();
        MultipartFile file = xlsx(List.of(HEADER, validRow("5201", "S001")));

        BadRequestException e = assertThrows(BadRequestException.class,
                () -> villageService.uploadRegionFile(file, COMMUNITY, null));

        assertEquals(10005, e.getCode());
        verify(villageRepository, never()).getRegionDetails();
        // the lock belongs to the other upload: it must not be deleted by the rejected one
        verify(stringRedisTemplate, never()).delete(startsWith(LOCK_PREFIX));
        assertEquals(tempFilesBefore, uploadTempFileCount());
    }

    @Test
    void upload_success_releasesLockAndDeletesTempFile() throws IOException {
        long tempFilesBefore = uploadTempFileCount();

        villageService.uploadRegionFile(xlsx(List.of(HEADER, validRow("5201", "S001"))), COMMUNITY, null);

        verify(stringRedisTemplate, times(1)).delete(startsWith(LOCK_PREFIX));
        assertEquals(tempFilesBefore, uploadTempFileCount());
    }

    // ---- failure semantics ----

    @Test
    void upload_rowThatFailsToPersist_isSkippedAndRemainingRowsContinue() throws IOException {
        when(subVillageRepository.findByCodeAndVillageIdAndIsDeletedFalse(eq("S002"), anyLong()))
                .thenThrow(new IllegalStateException("simulated persistence failure"));
        List<Object[]> rows = List.of(HEADER, validRow("5201", "S001"), validRow("5201", "S002"),
                validRow("5201", "S003"));

        RegionUploadResult result = villageService.uploadRegionFile(xlsx(rows), COMMUNITY, null);

        // no surrounding transaction and no rollback: the failing row is logged and skipped after its parents were
        // matched, the other rows are processed in full, and the upload still succeeds
        assertEquals(3 * MATCHES_PER_VALID_ROW - 1, result.getMatched());
        verify(stringRedisTemplate, times(1)).delete(startsWith(LOCK_PREFIX));
    }

    // ---- limits ----

    @Test
    void upload_fileLargerThanConfiguredSize_isRejectedBeforeLocking() throws IOException {
        ReflectionTestUtils.setField(villageService, "uploadMaxFileSizeBytes", 100L);
        MultipartFile file = xlsx(List.of(HEADER, validRow("5201", "S001")));

        BadRequestException e = assertThrows(BadRequestException.class,
                () -> villageService.uploadRegionFile(file, COMMUNITY, null));

        assertEquals(AdminConstants.UPLOAD_LIMIT_ERROR_CODE, e.getCode());
        assertEquals(String.format(AdminConstants.MSG_UPLOAD_FILE_TOO_LARGE, 100L), e.getMessage());
        verify(valueOperations, never()).setIfAbsent(anyString(), anyString(), any(Duration.class));
    }

    @Test
    void upload_moreRowsThanConfigured_isRejectedBeforeAnyDatabaseWork() throws IOException {
        ReflectionTestUtils.setField(villageService, "uploadMaxRows", 2L);
        long tempFilesBefore = uploadTempFileCount();
        MultipartFile file = xlsx(List.of(HEADER, validRow("5201", "S001"), validRow("5201", "S002"),
                validRow("5201", "S003")));

        BadRequestException e = assertThrows(BadRequestException.class,
                () -> villageService.uploadRegionFile(file, COMMUNITY, null));

        assertEquals(AdminConstants.UPLOAD_LIMIT_ERROR_CODE, e.getCode());
        assertEquals(String.format(AdminConstants.MSG_UPLOAD_TOO_MANY_ROWS, 2L), e.getMessage());
        verify(villageRepository, never()).getRegionDetails();
        verifyNothingPersisted();
        verify(stringRedisTemplate, times(1)).delete(startsWith(LOCK_PREFIX));
        assertEquals(tempFilesBefore, uploadTempFileCount());
    }

    @Test
    void upload_moreColumnsThanConfigured_isRejected() throws IOException {
        ReflectionTestUtils.setField(villageService, "uploadMaxColumns", 5);
        MultipartFile file = xlsx(List.of(HEADER, validRow("5201", "S001")));

        BadRequestException e = assertThrows(BadRequestException.class,
                () -> villageService.uploadRegionFile(file, COMMUNITY, null));

        assertEquals(String.format(AdminConstants.MSG_UPLOAD_TOO_MANY_COLUMNS, 5), e.getMessage());
        verify(villageRepository, never()).getRegionDetails();
    }

    @Test
    void upload_worksheetLargerThanUncompressedLimit_isRejected() throws IOException {
        ReflectionTestUtils.setField(villageService, "uploadMaxUncompressedBytes", 200L);
        MultipartFile file = xlsx(List.of(HEADER, validRow("5201", "S001")));

        BadRequestException e = assertThrows(BadRequestException.class,
                () -> villageService.uploadRegionFile(file, COMMUNITY, null));

        assertEquals(AdminConstants.MSG_UPLOAD_CONTENT_TOO_LARGE, e.getMessage());
        verify(villageRepository, never()).getRegionDetails();
    }

    // ---- row limit (UHIS-2981 P2-2): bounds how long the synchronous request can run ----

    @Test
    void upload_rowLimit_defaultsToOneHundredThousandAndIsConfigurable() {
        assertEquals(100_000L, ReflectionTestUtils.getField(villageService, "uploadMaxRows"));
        assertEquals(AdminConstants.DEFAULT_UPLOAD_MAX_ROWS, ReflectionTestUtils.getField(villageService, "uploadMaxRows"));
    }

    @Test
    void upload_exactlyAtTheRowLimit_isAcceptedAndOneRowOverIsRejected() throws IOException {
        ReflectionTestUtils.setField(villageService, "uploadMaxRows", 3L);
        List<Object[]> atLimit = List.of(HEADER, validRow("5201", "S001"), validRow("5201", "S002"), validRow("5201", "S003"));
        List<Object[]> overLimit = List.of(HEADER, validRow("5201", "S001"), validRow("5201", "S002"),
                validRow("5201", "S003"), validRow("5201", "S004"));

        MultipartFile overLimitUpload = xlsx(overLimit);

        RegionUploadResult accepted = villageService.uploadRegionFile(xlsx(atLimit), COMMUNITY, null);
        BadRequestException rejected = assertThrows(BadRequestException.class,
                () -> villageService.uploadRegionFile(overLimitUpload, COMMUNITY, null));

        assertEquals(3 * MATCHES_PER_VALID_ROW, accepted.getMatched());
        assertEquals(AdminConstants.UPLOAD_LIMIT_ERROR_CODE, rejected.getCode());
        assertEquals(String.format(AdminConstants.MSG_UPLOAD_TOO_MANY_ROWS, 3L), rejected.getMessage());
    }

    // ---- fingerprint lock and retries (a client that timed out and uploads again) ----

    /** Lock stub with Redis SET NX semantics: the first caller per key wins, later callers see {@code false}. */
    private java.util.concurrent.ConcurrentMap<String, Boolean> useSetIfAbsentSemantics() {
        java.util.concurrent.ConcurrentMap<String, Boolean> held = new java.util.concurrent.ConcurrentHashMap<>();
        when(valueOperations.setIfAbsent(anyString(), anyString(), any(Duration.class)))
                .thenAnswer(invocation -> held.putIfAbsent(invocation.getArgument(0), Boolean.TRUE) == null);
        when(stringRedisTemplate.delete(anyString())).thenAnswer(invocation -> held.remove(invocation.<String>getArgument(0)) != null);
        return held;
    }

    @Test
    void upload_retryWhileTheOriginalIsStillProcessing_isRejectedWith10005AndDoesNotProcessTwice() throws Exception {
        java.util.concurrent.ConcurrentMap<String, Boolean> held = useSetIfAbsentSemantics();
        BlockedUpload original = startBlockedUpload(List.of(HEADER, validRow("5201", "S001")), null);
        try {
            // the client "timed out" and sends the same file again while the first request is still running
            MultipartFile retry = xlsx(List.of(HEADER, validRow("5201", "S001")));
            BadRequestException duplicate = assertThrows(BadRequestException.class,
                    () -> villageService.uploadRegionFile(retry, COMMUNITY, null));

            assertEquals(10005, duplicate.getCode());
            assertEquals(AdminConstants.MSG_UPLOAD_POD_BUSY, duplicate.getMessage());
            assertEquals(1, held.size(), "the original upload keeps its fingerprint lock");
            verify(villageRepository, times(1)).getRegionDetails();

            original.release.countDown();
            assertEquals(MATCHES_PER_VALID_ROW, original.result.get(60, TimeUnit.SECONDS).getMatched());
            assertTrue(held.isEmpty(), "lock is released when the original upload finishes");
            verify(stringRedisTemplate, times(1)).delete(startsWith(LOCK_PREFIX));
        } finally {
            original.close();
        }
    }

    @Test
    void upload_afterTheOriginalFinished_sameFileIsProcessedAgainAsAnIdempotentReUpload() throws IOException {
        useSetIfAbsentSemantics();
        List<Object[]> rows = List.of(HEADER, validRow("5201", "S001"));

        RegionUploadResult first = villageService.uploadRegionFile(xlsx(rows), COMMUNITY, null);
        RegionUploadResult second = villageService.uploadRegionFile(xlsx(rows), COMMUNITY, null);

        assertEquals(first.getMatched(), second.getMatched());
        assertEquals(0, second.getCreated());
        verify(villageRepository, times(2)).getRegionDetails();
    }

    @Test
    void upload_lockKeyDependsOnTheFileContentAndTheCountry() throws IOException {
        java.util.List<String> keys = new java.util.ArrayList<>();
        when(valueOperations.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenAnswer(invocation -> {
            keys.add(invocation.getArgument(0));
            return true;
        });
        MultipartFile a = xlsx(List.of(HEADER, validRow("5201", "S001")));
        MultipartFile sameAsA = xlsx(List.of(HEADER, validRow("5201", "S001")));
        MultipartFile different = xlsx(List.of(HEADER, validRow("5201", "S002")));

        villageService.uploadRegionFile(a, COMMUNITY, 61L);
        villageService.uploadRegionFile(sameAsA, COMMUNITY, 61L);
        villageService.uploadRegionFile(a, COMMUNITY, 62L);
        villageService.uploadRegionFile(different, COMMUNITY, 61L);

        assertEquals(keys.get(0), keys.get(1), "same bytes and country share one lock");
        assertNotEquals(keys.get(0), keys.get(2), "another country has its own lock");
        assertNotEquals(keys.get(0), keys.get(3), "a re-saved file with other bytes is not blocked by the fingerprint");
        assertTrue(keys.stream().allMatch(key -> key.startsWith(LOCK_PREFIX)));
    }

    // ---- one upload per pod (UHIS-2981 P2-3) ----

    /** An upload held inside row processing until {@link #release} is counted down. */
    private final class BlockedUpload {
        private final CountDownLatch release = new CountDownLatch(1);
        private final ExecutorService caller = Executors.newSingleThreadExecutor();
        private Future<RegionUploadResult> result;

        void close() {
            release.countDown();
            caller.shutdownNow();
        }
    }

    /** Starts an upload and returns once it is processing rows, i.e. holds the pod permit. */
    private BlockedUpload startBlockedUpload(List<Object[]> rows, Long countryId) throws Exception {
        BlockedUpload upload = new BlockedUpload();
        AtomicInteger started = new AtomicInteger();
        when(subVillageService.isValidSubVillageCode(anyString())).thenAnswer(invocation -> {
            started.incrementAndGet();
            upload.release.await(30, TimeUnit.SECONDS);
            return true;
        });
        MultipartFile file = xlsx(rows);
        upload.result = upload.caller.submit(() -> villageService.uploadRegionFile(file, COMMUNITY, countryId));
        assertTrue(awaitCondition(() -> started.get() >= 1), "the first upload should be processing");
        return upload;
    }

    private Semaphore podPermit() {
        return (Semaphore) ReflectionTestUtils.getField(villageService, "uploadPermit");
    }

    private void assertPodIsFree() throws IOException {
        assertEquals(1, podPermit().availablePermits(), "pod permit must be free");
        // and a normal upload can run
        assertEquals(MATCHES_PER_VALID_ROW,
                villageService.uploadRegionFile(xlsx(List.of(HEADER, validRow("5201", "S900"))), COMMUNITY, null).getMatched());
        assertEquals(1, podPermit().availablePermits());
    }

    @Test
    void upload_whileAnotherUploadRuns_aDifferentFileIsRejectedPromptlyBeforeAnyFileOrWorkbookWork() throws Exception {
        long tempFilesBefore = uploadTempFileCount();
        BlockedUpload first = startBlockedUpload(List.of(HEADER, validRow("5201", "S001")), null);
        try {
            assertEquals(0, podPermit().availablePermits(), "the running upload holds the pod permit");
            long tempFilesWhileRunning = uploadTempFileCount();
            assertEquals(tempFilesBefore + 1, tempFilesWhileRunning);
            MultipartFile other = org.mockito.Mockito.spy(xlsx(List.of(HEADER, validRow("5201", "S002"))));

            BadRequestException rejected = org.junit.jupiter.api.Assertions.assertTimeoutPreemptively(
                    java.time.Duration.ofSeconds(5),
                    () -> assertThrows(BadRequestException.class, () -> villageService.uploadRegionFile(other, COMMUNITY, null)));

            assertEquals(10005, rejected.getCode());
            assertEquals(AdminConstants.MSG_UPLOAD_POD_BUSY, rejected.getMessage());
            // no file read, no fingerprint lock, no temp copy, no workbook scan, no region metadata load
            verify(other, never()).getInputStream();
            verify(valueOperations, times(1)).setIfAbsent(anyString(), anyString(), any(Duration.class));
            verify(villageRepository, times(1)).getRegionDetails();
            assertEquals(tempFilesWhileRunning, uploadTempFileCount());
            // the rejection neither took nor released the running upload's permit or lock
            assertEquals(0, podPermit().availablePermits());
            verify(stringRedisTemplate, never()).delete(startsWith(LOCK_PREFIX));

            first.release.countDown();
            assertEquals(MATCHES_PER_VALID_ROW, first.result.get(60, TimeUnit.SECONDS).getMatched());
            assertEquals(tempFilesBefore, uploadTempFileCount());
        } finally {
            first.close();
        }
        assertPodIsFree();
    }

    @Test
    void upload_whileAnotherUploadRuns_aDifferentCountryIsAlsoRejected() throws Exception {
        BlockedUpload first = startBlockedUpload(List.of(HEADER, validRow("5201", "S001")), 51L);
        try {
            MultipartFile otherCountry = xlsx(List.of(HEADER, validRow("5201", "S001")));

            BadRequestException rejected = assertThrows(BadRequestException.class,
                    () -> villageService.uploadRegionFile(otherCountry, COMMUNITY, 52L));

            assertEquals(10005, rejected.getCode());
            assertEquals(AdminConstants.MSG_UPLOAD_POD_BUSY, rejected.getMessage());

            first.release.countDown();
            first.result.get(60, TimeUnit.SECONDS);
        } finally {
            first.close();
        }
        assertPodIsFree();
    }

    @Test
    void upload_podPermitIsReleasedAfterSuccess_andTheNextUploadRuns() throws IOException {
        assertEquals(1, podPermit().availablePermits());

        villageService.uploadRegionFile(xlsx(List.of(HEADER, validRow("5201", "S001"))), COMMUNITY, null);

        assertPodIsFree();
    }

    @Test
    void upload_validationErrors_neverTakeThePermit() throws IOException {
        MultipartFile empty = new MockMultipartFile("file", "region.xlsx", XLSX_CONTENT_TYPE, new byte[0]);
        MultipartFile wrongType = new MockMultipartFile("file", "region.pdf", "application/pdf", new byte[]{1});
        MultipartFile valid = xlsx(List.of(HEADER, validRow("5201", "S001")));

        assertThrows(DataNotFoundException.class, () -> villageService.uploadRegionFile(empty, COMMUNITY, null));
        assertThrows(DataNotFoundException.class, () -> villageService.uploadRegionFile(wrongType, COMMUNITY, null));
        assertThrows(BadRequestException.class, () -> villageService.uploadRegionFile(valid, COMMUNITY, -1L));

        assertPodIsFree();
        verify(valueOperations, times(1)).setIfAbsent(anyString(), anyString(), any(Duration.class));
    }

    @Test
    void upload_dbPoolTooSmall_failsBeforeThePermit() throws IOException {
        ReflectionTestUtils.setField(villageService, "dataSource", poolOf(2));
        MultipartFile file = xlsx(List.of(HEADER, validRow("5201", "S001")));

        assertThrows(IllegalStateException.class, () -> villageService.uploadRegionFile(file, COMMUNITY, null));

        assertEquals(1, podPermit().availablePermits());
    }

    @Test
    void upload_failuresInsideTheUpload_alwaysReleaseThePermit() throws IOException {
        // missing header column
        Object[] headerWithoutVillageCode = {"country", "country code", "district", "district code", "chiefdom",
                "chiefdom code", "village", "sub village"};
        MultipartFile badHeader = xlsx(List.of(headerWithoutVillageCode, validRow("5201", "S001")));
        assertThrows(DataNotFoundException.class, () -> villageService.uploadRegionFile(badHeader, COMMUNITY, null));
        assertEquals(1, podPermit().availablePermits());

        // corrupt content
        MultipartFile corrupt = xlsx("not a workbook".getBytes());
        assertThrows(DataNotFoundException.class, () -> villageService.uploadRegionFile(corrupt, COMMUNITY, null));
        assertEquals(1, podPermit().availablePermits());

        // row limit exceeded
        ReflectionTestUtils.setField(villageService, "uploadMaxRows", 1L);
        MultipartFile tooMany = xlsx(List.of(HEADER, validRow("5201", "S001"), validRow("5201", "S002")));
        assertThrows(BadRequestException.class, () -> villageService.uploadRegionFile(tooMany, COMMUNITY, null));
        assertEquals(1, podPermit().availablePermits());
        ReflectionTestUtils.setField(villageService, "uploadMaxRows", AdminConstants.DEFAULT_UPLOAD_MAX_ROWS);

        // database failure while loading the region metadata
        when(villageRepository.getRegionDetails()).thenThrow(new IllegalStateException("database is down"));
        MultipartFile dbDown = xlsx(List.of(HEADER, validRow("5201", "S001")));
        assertThrows(DataNotFoundException.class, () -> villageService.uploadRegionFile(dbDown, COMMUNITY, null));
        assertEquals(1, podPermit().availablePermits());

        // a failed upload followed by a retry of the same file succeeds once the database is back
        org.mockito.Mockito.doReturn(List.of(existingRegion())).when(villageRepository).getRegionDetails();
        assertEquals(MATCHES_PER_VALID_ROW, villageService.uploadRegionFile(dbDown, COMMUNITY, null).getMatched());
        assertPodIsFree();
        verify(stringRedisTemplate, times(6)).delete(startsWith(LOCK_PREFIX));
    }

    @Test
    void upload_fingerprintLockHeldByAnotherPod_keepsItsMessageAndReleasesThePermit() throws IOException {
        when(valueOperations.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(false);
        MultipartFile file = xlsx(List.of(HEADER, validRow("5201", "S001")));

        BadRequestException e = assertThrows(BadRequestException.class,
                () -> villageService.uploadRegionFile(file, COMMUNITY, null));

        assertEquals(10005, e.getCode());
        assertEquals("This file is already being processed. Please wait for it to complete.", e.getMessage());
        assertEquals(1, podPermit().availablePermits());
        verify(stringRedisTemplate, never()).delete(startsWith(LOCK_PREFIX));
        when(valueOperations.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(true);
        assertPodIsFree();
    }

    @Test
    void upload_permitIsOnePerServiceInstanceAndSizedFromTheConstant() {
        assertEquals(AdminConstants.UPLOAD_MAX_CONCURRENT_PER_POD, podPermit().availablePermits());
        assertEquals(1, AdminConstants.UPLOAD_MAX_CONCURRENT_PER_POD);
        assertEquals(10005, AdminConstants.UPLOAD_BUSY_ERROR_CODE);
    }

    // ---- per-upload lookup caching ----

    @Test
    void upload_looksUpCountryRegionCodeOncePerUpload() throws IOException {
        List<Object[]> rows = List.of(HEADER, validRow("5201", "S001"), validRow("5201", "S002"),
                validRow("5201", "S003"), validRow("5201", "S004"));

        villageService.uploadRegionFile(xlsx(rows), COMMUNITY, null);

        verify(countryRepository, times(1)).getRegionCodeByCountryId(1L);
    }

    @Test
    void upload_retriesRegionCodeUpdateOnNextRow_whenUpdateAffectedNoRows() throws IOException {
        when(countryRepository.getRegionCodeByCountryId(1L)).thenReturn(null);
        when(countryRepository.updateRegionCodeIfBlank(1L, "SL")).thenReturn(0);
        List<Object[]> rows = List.of(HEADER, validRow("5201", "S001"), validRow("5201", "S002"));

        villageService.uploadRegionFile(xlsx(rows), COMMUNITY, null);

        verify(countryRepository, times(2)).updateRegionCodeIfBlank(1L, "SL");
    }

    // ---- large workbook: every row processed, parsing is back-pressured by the batch pool ----

    @Test
    void upload_sixtyThousandRows_areAllProcessedAndParsingBlocksWhenThePoolIsSaturated() throws Exception {
        int poolSize = 2;
        int chunkSize = 500;
        ReflectionTestUtils.setField(villageService, "uploadThreadPoolSize", poolSize);
        ReflectionTestUtils.setField(villageService, "uploadChunkSize", chunkSize);

        Path file = Files.createTempFile("large-region-", ".xlsx");
        MultipartFile upload;
        try {
            XlsxTestFiles.write(file, largeRows());
            upload = xlsx(Files.readAllBytes(file));
        } finally {
            Files.deleteIfExists(file);
        }

        CountDownLatch release = new CountDownLatch(1);
        AtomicInteger blocked = new AtomicInteger();
        AtomicInteger running = new AtomicInteger();
        AtomicInteger maxRunning = new AtomicInteger();
        when(subVillageService.isValidSubVillageCode(anyString())).thenAnswer(invocation -> {
            int now = running.incrementAndGet();
            maxRunning.accumulateAndGet(now, Math::max);
            if (blocked.getAndIncrement() < poolSize) {
                release.await(HOLD_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            }
            running.decrementAndGet();
            return true;
        });

        ExecutorService caller = Executors.newSingleThreadExecutor(r -> new Thread(r, "upload-caller"));
        try {
            Future<RegionUploadResult> result = caller.submit(() -> villageService.uploadRegionFile(upload, COMMUNITY, null));
            Thread callerThread = awaitThread("upload-caller");

            // both pool threads are held on the first rows of their batches, so the parser may read at most
            // poolSize + 1 batches ahead and must then park in the dispatcher instead of buffering the file
            assertTrue(awaitCondition(() -> blocked.get() >= poolSize && isParkedOnSemaphore(callerThread)),
                    "parser should block once poolSize batches are in flight");
            assertTrue(blocked.get() <= poolSize + 1, "no batch beyond the pool size may start while saturated");

            release.countDown();
            RegionUploadResult uploaded = result.get(HOLD_TIMEOUT_SECONDS, TimeUnit.SECONDS);

            assertEquals((long) LARGE_ROW_COUNT * MATCHES_PER_VALID_ROW, uploaded.getMatched());
            assertEquals(0, uploaded.getCreated());
            assertTrue(maxRunning.get() <= poolSize, "never more than poolSize batches run at once");
            verifyNothingPersisted();
        } finally {
            release.countDown();
            caller.shutdownNow();
        }
    }

    // ---- worker count follows the database pool (UHIS-2981 P1-1) ----

    private static HikariDataSource poolOf(int maximumPoolSize) {
        HikariDataSource dataSource = mock(HikariDataSource.class);
        when(dataSource.getMaximumPoolSize()).thenReturn(maximumPoolSize);
        return dataSource;
    }

    /** Uploads rows while holding the first {@code configuredWorkers} row lookups; returns how many workers started. */
    private int workersStartedFor(int dbMaxPoolSize, int configuredWorkers) throws Exception {
        ReflectionTestUtils.setField(villageService, "dataSource", poolOf(dbMaxPoolSize));
        ReflectionTestUtils.setField(villageService, "uploadThreadPoolSize", configuredWorkers);
        ReflectionTestUtils.setField(villageService, "uploadChunkSize", 2);
        List<Object[]> rows = new java.util.ArrayList<>();
        rows.add(HEADER);
        for (int i = 1; i <= 80; i++) {
            rows.add(validRow("5201", String.format("S%03d", i)));
        }
        MultipartFile upload = xlsx(rows);
        CountDownLatch release = new CountDownLatch(1);
        AtomicInteger blocked = new AtomicInteger();
        when(subVillageService.isValidSubVillageCode(anyString())).thenAnswer(invocation -> {
            if (blocked.incrementAndGet() <= configuredWorkers) {
                release.await(30, TimeUnit.SECONDS);
            }
            return true;
        });
        ExecutorService caller = Executors.newSingleThreadExecutor();
        try {
            Future<RegionUploadResult> result = caller.submit(() -> villageService.uploadRegionFile(upload, COMMUNITY, null));
            int expected = Math.min(configuredWorkers, Math.max(1, (dbMaxPoolSize - 1) / 2));
            assertTrue(awaitCondition(() -> blocked.get() >= expected), "workers should start");
            pause(300);
            int started = blocked.get();
            release.countDown();
            RegionUploadResult uploaded = result.get(60, TimeUnit.SECONDS);
            assertEquals((long) 80 * MATCHES_PER_VALID_ROW, uploaded.getMatched());
            return started;
        } finally {
            release.countDown();
            caller.shutdownNow();
        }
    }

    @Test
    void upload_dbPoolOfTen_runsFourWorkers() throws Exception {
        assertEquals(4, workersStartedFor(10, 10));
    }

    @Test
    void upload_dbPoolOfTwentyOne_runsAllTenConfiguredWorkers() throws Exception {
        assertEquals(10, workersStartedFor(21, 10));
    }

    @Test
    void upload_largeDbPool_doesNotExceedConfiguredWorkers() throws Exception {
        assertEquals(3, workersStartedFor(100, 3));
    }

    @Test
    void upload_dbPoolTooSmall_failsClearlyBeforeLockingOrReadingTheFile() throws IOException {
        ReflectionTestUtils.setField(villageService, "dataSource", poolOf(2));
        long tempFilesBefore = uploadTempFileCount();
        MultipartFile file = xlsx(List.of(HEADER, validRow("5201", "S001")));

        IllegalStateException e = assertThrows(IllegalStateException.class,
                () -> villageService.uploadRegionFile(file, COMMUNITY, null));

        assertEquals(String.format(AdminConstants.MSG_UPLOAD_DB_POOL_TOO_SMALL, 3, 2), e.getMessage());
        verify(valueOperations, never()).setIfAbsent(anyString(), anyString(), any(Duration.class));
        verify(villageRepository, never()).getRegionDetails();
        assertEquals(tempFilesBefore, uploadTempFileCount());
    }

    @Test
    void upload_unknownDataSource_keepsConfiguredWorkersAndStillWorks() throws IOException {
        ReflectionTestUtils.setField(villageService, "dataSource", mock(javax.sql.DataSource.class));

        RegionUploadResult result = villageService.uploadRegionFile(
                xlsx(List.of(HEADER, validRow("5201", "S001"))), COMMUNITY, null);

        assertEquals(MATCHES_PER_VALID_ROW, result.getMatched());
    }

    @Test
    void upload_workerLimitStartupLog_neverThrows() {
        ReflectionTestUtils.setField(villageService, "dataSource", poolOf(1));

        assertDoesNotThrow(() -> ReflectionTestUtils.invokeMethod(villageService, "logUploadWorkerLimit"));
    }

    /** Waits for {@code millis} without {@code Thread.sleep}; returns early if the thread is interrupted. */
    private static void pause(long millis) {
        long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(millis);
        long remaining = deadline - System.nanoTime();
        while (remaining > 0 && !Thread.currentThread().isInterrupted()) {
            LockSupport.parkNanos(remaining);
            remaining = deadline - System.nanoTime();
        }
    }

    private static Iterator<Object[]> largeRows() {
        return new Iterator<>() {
            private int next;

            @Override
            public boolean hasNext() {
                return next <= LARGE_ROW_COUNT;
            }

            @Override
            public Object[] next() {
                if (!hasNext()) {
                    throw new NoSuchElementException();
                }
                Object[] row = next == 0 ? HEADER : validRow("5201", String.format("S%06d", next));
                next++;
                return row;
            }
        };
    }

    private static Thread awaitThread(String name) throws InterruptedException {
        for (int attempt = 0; attempt < 500; attempt++) {
            for (Thread thread : Thread.getAllStackTraces().keySet()) {
                if (name.equals(thread.getName())) {
                    return thread;
                }
            }
            pause(10);
        }
        throw new IllegalStateException("thread not started: " + name);
    }

    private static boolean isParkedOnSemaphore(Thread thread) {
        for (StackTraceElement frame : thread.getStackTrace()) {
            if (frame.getClassName().contains("Semaphore")) {
                return true;
            }
        }
        return false;
    }

    private static boolean awaitCondition(java.util.function.BooleanSupplier condition) throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(SATURATION_TIMEOUT_SECONDS);
        while (System.nanoTime() < deadline) {
            if (condition.getAsBoolean()) {
                return true;
            }
            pause(POLL_INTERVAL_MILLIS);
        }
        return condition.getAsBoolean();
    }
}

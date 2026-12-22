package com.mdtlabs.coreplatform.spiceservice.common;

import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.MetaDataDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.MetaCodeDetails;
import com.mdtlabs.coreplatform.spiceservice.common.Repository.MetaCodeDetailsRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.service.StaticDataService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * <p>
 * Utility class for FHIR-related operations.
 * Provides methods for interacting with FHIR resources, including creating clients,
 * parsing and validating resources, and managing FHIR bundles.
 * </p>
 *
 * @author Nandhakumar Karthikeyan created on Feb 09, 2024
 */
@Slf4j
@Component
public class MetaUtils {

    @Autowired
    private MetaCodeDetailsRepository metaCodeDetailsRepository;

    @Autowired
    private RedisTemplate<String, Map<String, MetaCodeDetails>> redisTemplate;

    @Autowired
    private RedisTemplate<String, Map<String, List<MetaDataDTO>>> metaRedisTemplate;

    private Map<String, MetaCodeDetails> codeDetails = new HashMap<>();

    @Autowired
    private StaticDataService staticDataService;

    private ConfigVersionService configVersionService;

    /** UHIS-3200: used only while config.version.enabled is on; reloads when config:version moves. */
    private final ConfigVersionService.Cache<Map<String, MetaCodeDetails>> codeDetailsCache = new ConfigVersionService.Cache<>();

    @Autowired
    public void setConfigVersionService(ConfigVersionService configVersionService) {
        this.configVersionService = configVersionService;
    }

    /**
     * Initializes the roles map in Redis with MetaCodeDetails.
     * <p>
     * This method attempts to retrieve a list of {@link MetaCodeDetails} from Redis. If the retrieval is successful but
     * the list is empty, it proceeds to load the data into Redis using {@link #loadRedisData(List)}. The method updates
     * the local {@code codeDetails} map with the first item from the retrieved or loaded list.
     * </p>
     *
     * @return A map of {@link MetaCodeDetails} representing the roles, fetched or loaded into Redis.
     */
    public Map<String, MetaCodeDetails> initiateCodesMap() {
        List<Map<String, MetaCodeDetails>> roleListRedis = new ArrayList<>();
        try {
            roleListRedis = redisTemplate.opsForList()
                    .range(Constants.META_CODE_DETAILS_REDIS_KEY, Constants.ZERO, Constants.ONE);

        } catch (Exception exception) {
            Logger.logError(exception.getMessage(), exception);
        }
        if (!Objects.isNull(roleListRedis) && roleListRedis.isEmpty()) {
            roleListRedis = loadRedisData(roleListRedis);
        }
        codeDetails = roleListRedis.get(Constants.ZERO);
        return roleListRedis.get(Constants.ZERO);
    }

    /**
     * Loads MetaCodeDetails data into Redis.
     * <p>
     * This method clears the existing list of MetaCodeDetails in Redis, generates a new map of MetaCodeDetails
     * by calling {@link #initiateMap()}, and pushes this new map into Redis. It then retrieves and returns
     * the updated list of MetaCodeDetails from Redis. This ensures that the Redis cache is refreshed with the
     * latest MetaCodeDetails data from the database.
     * </p>
     *
     * @param roleListRedis The current list of MetaCodeDetails in Redis to be refreshed.
     * @return The refreshed list of MetaCodeDetails from Redis.
     */
    /**
     * Loads the codes from the DB and REPLACES the shared Redis list (fhir-mapper reads it), so it holds exactly one
     * entry however many pods load at once. Delete first, then push.
     */
    private Map<String, MetaCodeDetails> loadCodes() {
        Map<String, MetaCodeDetails> codes = initiateMap();
        try {
            redisTemplate.delete(Constants.META_CODE_DETAILS_REDIS_KEY);
            redisTemplate.opsForList().leftPush(Constants.META_CODE_DETAILS_REDIS_KEY, codes);
        } catch (Exception exception) {
            Logger.logError(exception.getMessage(), exception);
        }
        return codes;
    }

    private List<Map<String, MetaCodeDetails>> loadRedisData(List<Map<String, MetaCodeDetails>> roleListRedis) {
        try {
            roleListRedis.clear();
            Map<String, MetaCodeDetails> codes = initiateMap();
            redisTemplate.opsForList().leftPush(Constants.META_CODE_DETAILS_REDIS_KEY, codes);
            roleListRedis = redisTemplate.opsForList()
                    .range(Constants.META_CODE_DETAILS_REDIS_KEY, Constants.ZERO, Constants.ONE);
        } catch (Exception exception) {
            Logger.logError(exception.getMessage(), exception);
        }

        return roleListRedis;
    }

    /**
     * Initializes a map of MetaCodeDetails.
     * <p>
     * Retrieves all MetaCodeDetails from the database and organizes them into a map where each key is the
     * name of the MetaCodeDetails and the value is the corresponding MetaCodeDetails object. This map is
     * used for quick lookup of MetaCodeDetails by name.
     * </p>
     *
     * @return A map of MetaCodeDetails organized by their name.
     */
    public Map<String, MetaCodeDetails> initiateMap() {
        List<MetaCodeDetails> codes = metaCodeDetailsRepository.findAllByIsActiveTrueAndIsDeletedFalse();
        Map<String, MetaCodeDetails> codesMap = new HashMap<>();
        for (MetaCodeDetails codeDetails : codes) {
            codesMap.put(codeDetails.getName(), codeDetails);
        }
        return codesMap;
    }

    /**
     * Retrieves the current map of MetaCodeDetails.
     * <p>
     * This method returns the current map of MetaCodeDetails that has been loaded into memory. If the map
     * has not been initialized yet, it should be initialized first by calling {@link #initiateCodesMap()}.
     * However, this call is commented out, implying that the initialization should be handled externally
     * before calling this method.
     * </p>
     *
     * @return The current map of MetaCodeDetails.
     */
    public Map<String, MetaCodeDetails> getCodeDetails() {
        if (configVersionService.isEnabled()) {
            return codeDetailsCache.get(configVersionService, this::loadCodes);
        }
        initiateCodesMap();
        return codeDetails;
    }

    /**
     * Retrieves the display text for a given key from the loaded {@link MetaCodeDetails}.
     * <p>
     * This method looks up {@link MetaCodeDetails} based on the provided key and returns the display text
     * associated with it. If the key does not exist or the {@link MetaCodeDetails} does not have a text value,
     * null is returned. This method is useful for obtaining human-readable text for codes stored in {@link MetaCodeDetails}.
     * </p>
     *
     * @param key The key used to retrieve the display text from {@link MetaCodeDetails}.
     * @return The display text associated with the key, or null if not found.
     */
    public String getText(String key) {
        MetaCodeDetails codeDetails = getCodeDetails().get(key);
        Map<String, List<MetaDataDTO>> valuesMap = metaRedisTemplate.opsForValue().get(Constants.META);
        if (Objects.isNull(valuesMap) || valuesMap.isEmpty()) {
            valuesMap = staticDataService.setMetaDateCache();
        }
        if (Objects.nonNull(valuesMap) && !valuesMap.isEmpty() && Objects.nonNull(codeDetails) &&
                Objects.nonNull(valuesMap.get(codeDetails.getFormName()))) {
            for (MetaDataDTO metaDataDTO : valuesMap.get(codeDetails.getFormName())) {
                if (key.equals(metaDataDTO.getValue())) {
                    codeDetails.setText(metaDataDTO.getDisplayValue());
                    break;
                }
            }
        }
        return (Objects.nonNull(codeDetails) && Objects.nonNull(codeDetails.getText())) ? codeDetails.getText() : key;
    }
}

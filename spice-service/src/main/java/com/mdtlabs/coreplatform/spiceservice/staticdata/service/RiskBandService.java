package com.mdtlabs.coreplatform.spiceservice.staticdata.service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.spiceservice.common.ConfigVersionService;
import com.mdtlabs.coreplatform.spiceservice.common.model.RiskBandSet;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.RiskBandSetRepository;

/**
 * UHIS-3413: reads and saves the risk thresholds. A reader gets a value for every threshold: the stored one when it is
 * present and valid, else the default (the number the code had before). The stored rows are remembered for a few
 * seconds so a risk calculation does not read the table every time; a save clears that at once on this server and
 * reaches the others within the interval. Saving follows {@link ClinicalFormAdminService}: SUPER_ADMIN or a super user,
 * save then {@link ConfigVersionService#bump()}, and a save that changes nothing does neither.
 */
@Service
public class RiskBandService {

    static final long MEMO_MS = 5000;

    private final RiskBandSetRepository repository;
    private final ConfigVersionService configVersionService;
    private final Map<String, Object> memo = new ConcurrentHashMap<>();
    private volatile long loadedAt;

    public RiskBandService(RiskBandSetRepository repository, ConfigVersionService configVersionService) {
        this.repository = repository;
        this.configVersionService = configVersionService;
    }

    /** Every threshold of a domain: stored when valid, else the default. */
    public Map<String, Object> effective(String domain) {
        Map<String, Object> merged = RiskBands.defaults(domain);
        Map<String, Object> stored = storedByDomain().get(domain);
        if (Objects.nonNull(stored)) {
            Map<String, Object> candidate = new LinkedHashMap<>(merged);
            candidate.putAll(stored);
            try {
                RiskBands.validate(domain, candidate);
                return candidate;
            } catch (BadRequestException _) {
                return merged;
            }
        }
        return merged;
    }

    /** The stored, valid sets by domain: what the handset is sent. A domain with nothing stored is absent. */
    public Map<String, Map<String, Object>> storedForHandset() {
        Map<String, Map<String, Object>> out = new LinkedHashMap<>();
        for (String domain : RiskBands.domains()) {
            if (storedByDomain().containsKey(domain)) {
                out.put(domain, effective(domain));
            }
        }
        return out;
    }

    /** One entry per domain, for the admin: what is stored and the defaults. */
    public List<Map<String, Object>> list() {
        MenuAdminService.requireAdmin();
        List<Map<String, Object>> out = new java.util.ArrayList<>();
        for (String domain : RiskBands.domains()) {
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("domain", domain);
            entry.put("thresholds", effective(domain));
            entry.put("defaults", RiskBands.defaults(domain));
            out.add(entry);
        }
        return out;
    }

    public Map<String, Object> update(String domain, Map<String, Object> thresholds) {
        MenuAdminService.requireAdmin();
        RiskBands.validate(domain, thresholds);
        RiskBandSet row = repository.findByIsDeletedFalseAndIsActiveTrue().stream()
                .filter(candidate -> domain.equals(candidate.getDomain())).findFirst()
                .orElseThrow(() -> new DataNotFoundException(RiskBands.INVALID_BAND, "No risk band row for " + domain));
        if (!equalNumbers(thresholds, row.getThresholds())) {
            row.setThresholds(new LinkedHashMap<>(thresholds));
            row.setVersion(Objects.isNull(row.getVersion()) ? 1 : row.getVersion() + 1);
            repository.save(row);
            loadedAt = 0;
            configVersionService.bump();
        }
        return effective(domain);
    }

    private Map<String, Map<String, Object>> storedByDomain() {
        long now = System.currentTimeMillis();
        if (now - loadedAt > MEMO_MS) {
            memo.clear();
            for (RiskBandSet row : repository.findByIsDeletedFalseAndIsActiveTrue()) {
                if (Objects.nonNull(row.getDomain()) && Objects.nonNull(row.getThresholds())) {
                    memo.put(row.getDomain(), row.getThresholds());
                }
            }
            loadedAt = now;
        }
        Map<String, Map<String, Object>> out = new LinkedHashMap<>();
        memo.forEach((domain, thresholds) -> {
            @SuppressWarnings("unchecked")
            Map<String, Object> typed = (Map<String, Object>) thresholds;
            out.put(domain, typed);
        });
        return out;
    }

    /** Numbers compare by value, so 7 and 7.0 are the same threshold. */
    private static boolean equalNumbers(Map<String, Object> left, Map<String, Object> right) {
        if (Objects.isNull(left) || Objects.isNull(right) || left.size() != right.size()) {
            return false;
        }
        for (Map.Entry<String, Object> entry : left.entrySet()) {
            Object other = right.get(entry.getKey());
            if (!(entry.getValue() instanceof Number a) || !(other instanceof Number b)
                    || Double.compare(a.doubleValue(), b.doubleValue()) != 0) {
                return false;
            }
        }
        return true;
    }
}

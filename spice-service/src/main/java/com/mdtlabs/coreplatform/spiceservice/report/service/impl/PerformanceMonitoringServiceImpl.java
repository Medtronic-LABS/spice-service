package com.mdtlabs.coreplatform.spiceservice.report.service.impl;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.FilterRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserVillageDTO;
import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.UserServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PerformanceReport;
import com.mdtlabs.coreplatform.spiceservice.report.service.PerformanceMonitoringService;

/**
 * <p>
 * This service class contain all the business logic for performance monitoring module and perform
 * all the performance monitoring operation here.
 * </p>
 *
 * @author Nandhakumar Karthikeyan created on July 30, 2024
 */
@Service
public class PerformanceMonitoringServiceImpl implements PerformanceMonitoringService {

    @Autowired
    UserServiceApiInterface userServiceApiInterface;

    @Autowired
    FhirServiceApiInterface fhirServiceApiInterface;

    /**
     * Create search request Dto for Get users
     *
     * @param requestDTO Request Object
     * @return SearchRequestDTO
     */
    private SearchRequestDTO getSearchRequestDTO(FilterRequestDTO requestDTO) {
        SearchRequestDTO searchRequestDTO = new SearchRequestDTO();
        searchRequestDTO.setSkip(requestDTO.getSkip());
        searchRequestDTO.setLimit(requestDTO.getLimit());
        if (Objects.isNull(requestDTO.getUserIds()) || requestDTO.getUserIds().isEmpty()) {
            searchRequestDTO.setUserId(UserContextHolder.getUserDto().getId());
        } else {
            searchRequestDTO.setUserIds(requestDTO.getUserIds());
            searchRequestDTO.setVillageIds(requestDTO.getVillageIds());
        }
        return searchRequestDTO;
    }

    @Override
    public List<PerformanceReport> getChwPerformanceMonitoringReport(FilterRequestDTO requestDTO) {
        SearchRequestDTO searchRequestDTO = getSearchRequestDTO(requestDTO);
        List<UserVillageDTO> users = userServiceApiInterface.getUsersByPeerSupervisorId(CommonUtil.getAuthToken(),
                CommonUtil.getAuthCookie(), CommonUtil.getClient(), searchRequestDTO);
        List<PerformanceReport> performanceReports = new ArrayList<>();
        if (!Objects.isNull(users) && !users.isEmpty()) {
            requestDTO.setFhirIds(new HashSet<>());
            requestDTO.setVillageIds(new HashSet<>());
            users.forEach(user -> {
                requestDTO.getFhirIds().add(user.getFhirId());
                requestDTO.getVillageIds().add(user.getVillageId());
            });

            Map<String, Map<String, PerformanceReport>> reports = fhirServiceApiInterface.getPerformanceMonitoringReport(
                    CommonUtil.getAuthToken(), CommonUtil.getClient(), requestDTO);
            users.forEach(value -> {
                PerformanceReport performanceReport = new PerformanceReport();
                if (!Objects.isNull(reports) && !Objects.isNull(reports.get(String.valueOf(value.getVillageId()))) &&
                        !Objects.isNull(reports.get(String.valueOf(value.getVillageId())).get(value.getFhirId()))) {
                    Map<String, PerformanceReport> map = reports.get(String.valueOf(value.getVillageId()));
                    performanceReport = map.get(value.getFhirId());
                }
                performanceReport.setUserId(value.getFhirId());
                performanceReport.setVillageId(String.valueOf(value.getVillageId()));
                performanceReport.setChwName(
                        StringUtil.concatString(value.getFirstName(), Constants.EMPTY_SPACE, value.getLastName()));
                performanceReport.setVillageName(value.getVillageName());
                performanceReports.add(performanceReport);
            });
        }
        return performanceReports;
    }

}

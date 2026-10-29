package com.mdtlabs.coreplatform.spiceservice.membertransfer.service.impl;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.Locale;

import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserResponseDTO;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.AdminServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.FhirServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.UserServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.membertransfer.dto.MemberTransferAgeRange;
import com.mdtlabs.coreplatform.spiceservice.membertransfer.dto.MemberTransferMemberDTO;
import com.mdtlabs.coreplatform.spiceservice.membertransfer.dto.MemberTransferPageDTO;
import com.mdtlabs.coreplatform.spiceservice.membertransfer.service.MemberTransferService;

/**
 * {@inheritDoc}
 */
@Service
public class MemberTransferServiceImpl implements MemberTransferService {

    private static final int ID_REQUIRED_CODE = 21000;
    private static final int INVALID_HIERARCHY_CODE = 21001;
    private static final int INVALID_GENDER_CODE = 21002;
    private static final int INVALID_AGE_RANGE_CODE = 21003;
    private static final int INVALID_PAGING_CODE = 21004;
    private static final int INVALID_SEARCH_CODE = 21005;
    private static final int MAX_PAGE_SIZE = 100;
    private static final int MAX_SEARCH_LENGTH = 100;
    private static final Set<String> GENDERS = Set.of("male", "female", "other");

    private final FhirServiceApiInterface fhirServiceApiInterface;
    private final AdminServiceApiInterface adminServiceApiInterface;
    private final UserServiceApiInterface userServiceApiInterface;

    public MemberTransferServiceImpl(FhirServiceApiInterface fhirServiceApiInterface,
                                     AdminServiceApiInterface adminServiceApiInterface,
                                     UserServiceApiInterface userServiceApiInterface) {
        this.fhirServiceApiInterface = fhirServiceApiInterface;
        this.adminServiceApiInterface = adminServiceApiInterface;
        this.userServiceApiInterface = userServiceApiInterface;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public MemberTransferPageDTO getMemberList(Long divisionId, Long districtId, Long upazilaId, Long unionId,
                                               Long villageId, int skip, int limit, String gender,
                                               String ageRange, String search) {
        for (Long id : new Long[] {divisionId, districtId, upazilaId, unionId, villageId}) {
            if (Objects.isNull(id) || id <= 0) {
                throw new BadRequestException(ID_REQUIRED_CODE);
            }
        }
        if (skip < 0 || limit < 1 || limit > MAX_PAGE_SIZE) {
            throw new BadRequestException(INVALID_PAGING_CODE);
        }
        String searchText = StringUtils.trimToNull(search);
        if (Objects.nonNull(searchText) && searchText.length() > MAX_SEARCH_LENGTH) {
            throw new BadRequestException(INVALID_SEARCH_CODE);
        }
        String genderCode = null;
        if (StringUtils.isNotBlank(gender)) {
            genderCode = gender.trim().toLowerCase(Locale.ROOT);
            if (!GENDERS.contains(genderCode)) {
                throw new BadRequestException(INVALID_GENDER_CODE);
            }
        }
        MemberTransferAgeRange range = null;
        if (StringUtils.isNotBlank(ageRange)) {
            range = MemberTransferAgeRange.fromCode(ageRange)
                    .orElseThrow(() -> new BadRequestException(INVALID_AGE_RANGE_CODE));
        }
        String token = CommonUtil.getAuthToken();
        Long tenantId = UserContextHolder.getUserDto().getTenantId();
        if (!Boolean.TRUE.equals(adminServiceApiInterface.validateRegionHierarchy(token, tenantId, divisionId,
                districtId, upazilaId, unionId, villageId))) {
            throw new BadRequestException(INVALID_HIERARCHY_CODE);
        }
        MemberTransferPageDTO page = fhirServiceApiInterface.getMemberTransferMembers(token,
                CommonUtil.getClient(), districtId, unionId, villageId, skip, limit, genderCode,
                Objects.nonNull(range) ? range.getMinAge() : null,
                Objects.nonNull(range) ? range.getMaxAge() : null, searchText);
        if (Objects.isNull(page) || Objects.isNull(page.getMembers()) || page.getMembers().isEmpty()) {
            return new MemberTransferPageDTO(List.of(), Objects.isNull(page) ? 0 : page.getTotalCount());
        }
        populateShasthyaShebikaNames(page.getMembers(), token, tenantId);
        populateShasthyaKormiNames(page.getMembers(), token);
        return page;
    }

    private void populateShasthyaShebikaNames(List<MemberTransferMemberDTO> members, String token, Long tenantId) {
        List<Long> ids = members.stream().map(MemberTransferMemberDTO::getShasthyaShebikaId)
                .filter(Objects::nonNull).distinct().toList();
        if (ids.isEmpty()) {
            return;
        }
        try {
            Map<Long, String> names = adminServiceApiInterface.getShasthyaShebikaNamesByIds(token, tenantId, ids);
            if (Objects.nonNull(names)) {
                members.forEach(member -> member.setShasthyaShebikaName(
                        names.get(member.getShasthyaShebikaId())));
            }
        } catch (RuntimeException exception) {
            Logger.logError("Member transfer: failed to resolve SS names: " + exception.getMessage());
        }
    }

    private void populateShasthyaKormiNames(List<MemberTransferMemberDTO> members, String token) {
        List<Long> ids = members.stream().map(MemberTransferMemberDTO::getShasthyaKormiId)
                .filter(Objects::nonNull).distinct().toList();
        if (ids.isEmpty()) {
            return;
        }
        try {
            List<UserResponseDTO> users = userServiceApiInterface.getUsersByIds(token, CommonUtil.getClient(), ids)
                    .getBody();
            Map<Long, String> names = new HashMap<>();
            Set<Long> seen = new HashSet<>();
            if (Objects.nonNull(users)) {
                for (UserResponseDTO user : users) {
                    if (Objects.nonNull(user) && Objects.nonNull(user.getId()) && seen.add(user.getId())) {
                        names.put(user.getId(), StringUtils.trim(StringUtils.defaultString(user.getFirstName())
                                + " " + StringUtils.defaultString(user.getLastName())));
                    }
                }
            }
            members.forEach(member -> member.setShasthyaKormiName(names.get(member.getShasthyaKormiId())));
        } catch (RuntimeException exception) {
            Logger.logError("Member transfer: failed to resolve SK names: " + exception.getMessage());
        }
    }
}

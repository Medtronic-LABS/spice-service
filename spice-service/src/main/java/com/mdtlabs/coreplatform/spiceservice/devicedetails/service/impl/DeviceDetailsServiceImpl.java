package com.mdtlabs.coreplatform.spiceservice.devicedetails.service.impl;


import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.devicebinding.DeviceBindingService;
import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.DeviceDetails;
import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.devicedetails.repository.DeviceDetailsRepository;
import com.mdtlabs.coreplatform.spiceservice.devicedetails.service.DeviceDetailsService;

/**
 * This class implements the DeviceDetailsService interface and contains actual
 * business logic to perform operations on PatientVisit entity.
 *
 * @author Tamilarasi Shanmugasundaram created on Nov 2026
 */
@Service
public class DeviceDetailsServiceImpl implements DeviceDetailsService {

    /** error_messages.properties code: invalid device id or request (deliberately non-specific). */
    static final int INVALID_DEVICE_REQUEST = 21006;

    private final DeviceDetailsRepository deviceDetailsRepository;
    private final DeviceBindingService deviceBindingService;

    @Autowired
    public DeviceDetailsServiceImpl(DeviceDetailsRepository deviceDetailsRepository,
            DeviceBindingService deviceBindingService) {
        this.deviceDetailsRepository = deviceDetailsRepository;
        this.deviceBindingService = deviceBindingService;
    }

    /**
     * {@inheritDoc}
     *
     * <p>The binding itself is written at login (UHIS-3229, {@link DeviceBindingService}). This only
     * records the metadata and keys of the device.</p>
     *
     * <p><b>Enforcement on</b> ({@code DEVICE_BINDING_ENABLED=true}): the device id must be valid and equal the
     * login header, a whitelisted device writes no row, and a device active for another user is refused. A
     * unique violation from a concurrent request is reported as a rejection.</p>
     *
     * <p><b>Enforcement off</b> (default): none of those rules reject the call, so an app that does not send the
     * header yet, or two users sharing a device before the rollout, still get their keys stored. The partial
     * unique indexes on {@code device_details} apply regardless of the flag, so a row that would break them (the
     * device is active for another user, or the device id is missing or invalid) is stored inactive instead. It
     * stays resolvable by {@code refId}, which ignores the active flag.</p>
     */
    @Transactional
    public Map<String, Long> validateDeviceDetails(DeviceDetails deviceDetails, String appVersion,
            String headerDeviceId) {
        UserContextDTO userDto = UserContextHolder.getUserDto();
        boolean enforce = deviceBindingService.isEnforcementEnabled();
        String deviceId = DeviceBindingService.normalizeDeviceId(deviceDetails.getDeviceId());
        boolean validDeviceId = DeviceBindingService.isValidDeviceId(deviceId);
        rejectUnusableDeviceId(enforce, validDeviceId, deviceId, headerDeviceId, userDto.getId());
        if (enforce && deviceBindingService.isWhitelisted(deviceId)) {
            // Whitelisted devices are shared: no mapping row for them.
            return Map.of();
        }
        boolean activeForOtherUser = validDeviceId && deviceDetailsRepository
                .existsByDeviceIdIgnoreCaseAndIsActiveTrueAndIsDeletedFalseAndUserIdNot(deviceId, userDto.getId());
        rejectDeviceBoundToAnotherUser(enforce, activeForOtherUser, userDto.getId());
        List<DeviceDetails> activeRows = deviceDetailsRepository
                .findByUserIdAndIsActiveTrueAndIsDeletedFalse(userDto.getId());
        DeviceDetails current = validDeviceId ? activeRows.stream()
                .filter(row -> deviceId.equalsIgnoreCase(row.getDeviceId())).findFirst().orElse(null) : null;
        try {
            if (Objects.nonNull(current) && (Objects.isNull(current.getRefId())
                    || Objects.equals(current.getRefId(), deviceDetails.getRefId()))) {
                // Same device, same keys: update in place, so daily logins do not grow the table.
                copyMetadata(deviceDetails, current, appVersion);
                return Map.of(Constants.ID, deviceDetailsRepository.saveAndFlush(current).getId());
            }
            if (!enforce && (activeForOtherUser || !validDeviceId)) {
                // Flag off and the row cannot be the active one without breaking a unique index: keep the keys
                // (readable by refId) but do not touch the user's current binding.
                Logger.logInfo(String.format("[DeviceBinding] /devicedetails stored inactive (enforcement off) "
                        + "userId=%s deviceId=%s", userDto.getId(), deviceId));
                return Map.of(Constants.ID, deviceDetailsRepository
                        .saveAndFlush(newRow(deviceDetails, appVersion, userDto.getId(), false)).getId());
            }
            // First registration without a login-time row, a device change by an exempt user, or new keys
            // (e.g. reinstall): retire the active row, keep it for decrypting data under the old reference
            // id, and insert the new one.
            deviceDetailsRepository.deactivateActiveByUserId(userDto.getId());
            return Map.of(Constants.ID, deviceDetailsRepository
                    .saveAndFlush(newRow(deviceDetails, appVersion, userDto.getId(), true)).getId());
        } catch (DataIntegrityViolationException _) {
            Logger.logWarn(String.format("[DeviceBinding] /devicedetails unique violation userId=%s deviceId=%s",
                    userDto.getId(), deviceId));
            throw new BadRequestException(INVALID_DEVICE_REQUEST);
        }
    }

    /**
     * Rejects the call when enforcement is on and the device id is missing, malformed, or different from the one
     * presented at login. Extracted from {@link #validateDeviceDetails} so that method stays within the allowed
     * cognitive complexity; the condition and the message are unchanged.
     */
    private void rejectUnusableDeviceId(boolean enforce, boolean validDeviceId, String deviceId,
            String headerDeviceId, Long userId) {
        if (enforce && (!validDeviceId
                || !deviceId.equals(DeviceBindingService.normalizeDeviceId(headerDeviceId)))) {
            Logger.logWarn(String.format("[DeviceBinding] /devicedetails rejected userId=%s: device id missing, "
                    + "invalid or different from the login header", userId));
            throw new BadRequestException(INVALID_DEVICE_REQUEST);
        }
    }

    /**
     * Rejects the call when enforcement is on and the device is already the active device of another user.
     */
    private void rejectDeviceBoundToAnotherUser(boolean enforce, boolean activeForOtherUser, Long userId) {
        if (enforce && activeForOtherUser) {
            Logger.logWarn(String.format("[DeviceBinding] /devicedetails rejected userId=%s: device is active for "
                    + "another user", userId));
            throw new BadRequestException(INVALID_DEVICE_REQUEST);
        }
    }

    private DeviceDetails newRow(DeviceDetails source, String appVersion, Long userId, boolean active) {
        DeviceDetails row = new DeviceDetails();
        copyMetadata(source, row, appVersion);
        row.setUserId(userId);
        row.setActive(active);
        row.setDeleted(false);
        return row;
    }

    private void copyMetadata(DeviceDetails source, DeviceDetails target, String appVersion) {
        target.setDeviceId(DeviceBindingService.normalizeDeviceId(source.getDeviceId()));
        target.setName(source.getName());
        target.setType(source.getType());
        target.setModel(source.getModel());
        target.setVersion(source.getVersion());
        target.setAesKey(source.getAesKey());
        target.setRsaPublicKey(source.getRsaPublicKey());
        target.setRsaPrivateKey(source.getRsaPrivateKey());
        target.setAuthTag(source.getAuthTag());
        target.setTenantId(source.getTenantId());
        target.setRefId(source.getRefId());
        target.setVersionCode(source.getVersionCode());
        target.setAppVersion(appVersion);
        target.setLastLoggedIn(new Date());
    }

    /**
     * {@inheritDoc}
     */
    public DeviceDetails getDeviceByRefId(String refId) {
        return deviceDetailsRepository.findFirstByRefIdAndIsDeletedFalseOrderByIdDesc(refId);
    }

    /**
     * {@inheritDoc}
     */
    public DeviceDetails findByRefId(String deviceInfoId) {
        return deviceDetailsRepository.findFirstByRefIdAndIsDeletedFalseOrderByIdDesc(deviceInfoId);
    }

}
package com.mdtlabs.coreplatform.adminservice.apiinterface;

import java.util.List;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.HealthFacilityRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserResponseDTO;

/**
 * <p>
 * UserApiInterface is a interface that is used to communicate with user service.
 * </p>
 *
 * @author Karthick Murugesan Created on Jan 11, 2024
 */
@FeignClient(name = "user-service", url = "${app.user-service}")
public interface UserServiceApiInterface {

    /**
     * Adds a new administrator user.
     * <p>
     * This method sends a POST request to the user-service to add a new administrator user with the provided details.
     * It requires an authorization token, cookie and a client identifier in the headers for authentication and
     * authorization purposes.
     * </p>
     *
     * @param authorization The authorization token required to access the user-service.
     * @param cookie        The authorization cookie required to access the user-service.
     * @param client        The client identifier making the request.
     * @param request       The details of the administrator user to be added.
     * @return A {@link ResponseEntity} containing the added {@link UserResponseDTO} with the user's details.
     */
    @PostMapping("/organization/add-user")
    public ResponseEntity<UserResponseDTO> addAdmin(@RequestHeader(Constants.AUTHORIZATION) String authorization,
                                                    @RequestHeader(value = Constants.COOKIE_HEADER, required = false) String cookie,
                                                    @RequestHeader(Constants.CLIENT) String client, @RequestBody UserRequestDTO request);

    /**
     * Updates an existing administrator user's details.
     * <p>
     * This method sends a POST request to the user-service to update an existing administrator user with the provided details.
     * It requires an authorization token, cookie and a client identifier in the headers for authentication and authorization purposes.
     * </p>
     *
     * @param authorization The authorization token required to access the user-service.
     * @param cookie        The authorization cookie required to access the user-service.
     * @param client        The client identifier making the request.
     * @param request       The updated details of the administrator user.
     * @return A {@link ResponseEntity} containing the updated {@link UserResponseDTO} with the user's details.
     */
    @PostMapping("/organization/update-user")
    public ResponseEntity<UserResponseDTO> updateAdmin(@RequestHeader(Constants.AUTHORIZATION) String authorization,
                                                       @RequestHeader(value = Constants.COOKIE_HEADER, required = false) String cookie,
                                                       @RequestHeader(Constants.CLIENT) String client, @RequestBody UserRequestDTO request);

    /**
     * Removes an administrator user.
     * <p>
     * This method sends a POST request to the user-service to remove an administrator user identified by the provided search criteria.
     * It requires an authorization token, cookie and a client identifier in the headers for authentication and authorization purposes.
     * </p>
     *
     * @param authorization The authorization token required to access the user-service.
     * @param cookie        The authorization cookie required to access the user-service.
     * @param client        The client identifier making the request.
     * @param request       The search criteria to identify the administrator user to be removed.
     * @return A {@link ResponseEntity} containing the {@link UserResponseDTO} of the removed user as a confirmation of the action.
     */
    @PostMapping("/organization/remove-user")
    public ResponseEntity<UserResponseDTO> removeAdmin(@RequestHeader(Constants.AUTHORIZATION) String authorization,
                                                       @RequestHeader(value = Constants.COOKIE_HEADER, required = false) String cookie,
                                                       @RequestHeader(Constants.CLIENT) String client, @RequestBody SearchRequestDTO request);

    /**
     * Retrieves a list of peer supervisors for a given tenant.
     * <p>
     * This method sends a POST request to the user-service to retrieve a list of peer supervisors based on the provided search criteria.
     * It is secured with an authorization token, cookie and requires a client identifier in the headers for authentication and authorization purposes.
     * The method is useful for fetching supervisors who are peers within the same organizational structure or tenant.
     * </p>
     *
     * @param authorization The authorization token required to access the user-service.
     * @param cookie        The authorization cookie required to access the user-service.
     * @param client        The client identifier making the request.
     * @param request       The search criteria used to identify the tenant and potentially filter the supervisors.
     * @return A {@link ResponseEntity} containing a list of {@link UserResponseDTO} representing the peer supervisors.
     */
    @PostMapping("/user/tenant-peer-supervisors")
    public ResponseEntity<List<UserResponseDTO>> getPeerSupervisors(@RequestHeader(Constants.AUTHORIZATION) String authorization,
                                                                    @RequestHeader(value = Constants.COOKIE_HEADER, required = false) String cookie,
                                                                    @RequestHeader(Constants.CLIENT) String client, @RequestBody SearchRequestDTO request);

    /**
     * Updates the health facility information associated with an organization.
     * <p>
     * This method sends a POST request to the user-service to update the health facility information for an organization.
     * It requires an authorization token, cookie and a client identifier in the headers for authentication and authorization purposes.
     * The request body must contain the updated health facility information. This method is crucial for maintaining accurate
     * and up-to-date health facility data within the organization's records.
     * </p>
     *
     * @param authorization The authorization token required to access the user-service.
     * @param cookie        The authorization cookie required to access the user-service.
     * @param client        The client identifier making the request.
     * @param request       The health facility information to be updated.
     * @return A {@link ResponseEntity} indicating the success or failure of the update operation.
     */
    @PostMapping("/organization/update-healthfacility")
    public ResponseEntity<Boolean> udpateHealthFacilityOrganization(@RequestHeader(Constants.AUTHORIZATION) String authorization,
                                                                    @RequestHeader(value = Constants.COOKIE_HEADER, required = false) String cookie,
                                                                    @RequestHeader(Constants.CLIENT) String client, @RequestBody HealthFacilityRequestDTO request);


    @PostMapping("/user/validate-peer-supervisors")
    public ResponseEntity<Boolean> validatePeerSupervisors(@RequestHeader(Constants.AUTHORIZATION) String authorization,
            @RequestHeader(value = Constants.COOKIE_HEADER, required = false) String cookie,
            @RequestHeader(Constants.CLIENT) String client, @RequestBody SearchRequestDTO requestDTO);
    
    
}

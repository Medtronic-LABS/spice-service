package com.mdtlabs.coreplatform.adminservice.service;

import com.mdtlabs.coreplatform.adminservice.model.dto.DivisionDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ResponseListDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;

/**
 * Service contract for division-related operations.
 */
public interface DivisionService {

    /**
     * Retrieves active division list; optionally filtered by country id.
     *
     * @param searchRequestDTO request payload
     * @return division list response
     */
    ResponseListDTO<DivisionDTO> getDivisions(SearchRequestDTO searchRequestDTO);
}

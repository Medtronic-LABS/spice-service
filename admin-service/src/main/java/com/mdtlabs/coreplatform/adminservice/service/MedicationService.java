package com.mdtlabs.coreplatform.adminservice.service;

import java.util.List;
import java.util.Map;

import com.mdtlabs.coreplatform.adminservice.model.dto.MedicationDTO;
import com.mdtlabs.coreplatform.adminservice.model.entity.Classification;
import com.mdtlabs.coreplatform.adminservice.model.entity.DosageForm;
import com.mdtlabs.coreplatform.adminservice.model.entity.Medication;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ResponseListDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;

/**
 * <p>
 * This an interface class for organization module you can implemented this class in any
 * class.
 * </p>
 *
 * @author Karthick M created on Dec 30, 2023
 */
public interface MedicationService {

    /**
	 * <p>
	 * This method is used to add a new medication.
	 * </p>
	 *
	 * @param medication entity
	 * @return Medication Entity
	 */
	public List<Medication> createMedication(List<MedicationDTO> request);

	/**
	 * <p>
	 * This method is used to update a medication details like name.
	 * </p>
	 *
	 * @param medication - entity
	 * @return Medication Entity
	 */
	public Medication updateMedication(MedicationDTO medication);

	/**
	 * <p>
	 * This method retrieves a single medication's details.
	 * </p>
	 *
	 * @param requestDto - request dto
	 * @return Medication Entity
	 */
	public Medication getMedicationById(SearchRequestDTO request);

	/**
	 * <p>
	 * This method retrieves a single medication's details.
	 * </p>
	 *
	 * @param requestDto - request dto
	 * @return Medication Entity
	 */
	public Medication getMedicationByName(SearchRequestDTO request);

	/**
	 * <p>
	 * Retrieves all medication's details.
	 * </p>
	 *
	 * @param requestObject - request dto
	 * @return List of Medication Entity
	 */
	public  ResponseListDTO<MedicationDTO> getAllMedications(SearchRequestDTO request);

	/**
	 * <p>
	 * This method is used to update the status of a medication which is soft
	 * deleted.
	 * </p>
	 *
	 * @param requestDto - request dto
	 * @return Boolean - true or false
	 */
	public Boolean deleteMedicationById(SearchRequestDTO request);

	/**
	 * <p>
	 * Used to validate medication details.
	 * </p>
	 *
	 * @param medication - entity
	 * @return boolean - true of false
	 */
	public Boolean validateMedication(MedicationDTO medication);

	/**
	 * <p>
	 * Used to get other medication details.
	 * </p>
	 *
	 * @param countryId - country id
	 * @return Medication entity
	 */
	public Medication getOtherMedication(long countryId);

	/**
	 * Gets a list of classifications.
	 * 
	 * @param countryId
	 * @return List<Classification>
	 */
	public List<Classification> getClassifications(Long countryId);

	/**
	 * Gets a list of dosage forms.
	 * 
	 * @return List<DosageForm>
	 */
	public List<DosageForm> getDosageForms();

	/**
	 * Gets a list of Medication.
	 *
	 * @return List<MedicationDTO>
	 */
	ResponseListDTO<MedicationDTO> searchMedicationByName(SearchRequestDTO requestDTO);
}

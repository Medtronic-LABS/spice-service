package com.mdtlabs.coreplatform.spiceservice.staticdata.service;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.modelmapper.ModelMapper;
import org.modelmapper.TypeToken;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.junit.Assert.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserTenantsContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserResponseDTO;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.AdminServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.apiinterface.UserServiceApiInterface;
import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.common.TestConstants;
import com.mdtlabs.coreplatform.spiceservice.common.TestDataProvider;
import com.mdtlabs.coreplatform.spiceservice.common.dto.CounselledOnDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.DiseaseCategoryDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ExaminationDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.FormMetaDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.HealthFacilityDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MedicalSuppliesDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.MetaDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.ObstetricExaminationDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PregnancyHistoryDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.PresentingComplaintsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.StaticMetaDataResponseDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.StaticUserDataResponseDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.SystemicExaminationDTO;
import com.mdtlabs.coreplatform.spiceservice.common.model.CounselledOn;
import com.mdtlabs.coreplatform.spiceservice.common.model.DiseaseCategory;
import com.mdtlabs.coreplatform.spiceservice.common.model.Examination;
import com.mdtlabs.coreplatform.spiceservice.common.model.FormMeta;
import com.mdtlabs.coreplatform.spiceservice.common.model.MedicalSupplies;
import com.mdtlabs.coreplatform.spiceservice.common.model.Menu;
import com.mdtlabs.coreplatform.spiceservice.common.model.ObstetricExamination;
import com.mdtlabs.coreplatform.spiceservice.common.model.PregnancyHistory;
import com.mdtlabs.coreplatform.spiceservice.common.model.PresentingComplaints;
import com.mdtlabs.coreplatform.spiceservice.common.model.Symptom;
import com.mdtlabs.coreplatform.spiceservice.common.model.SystemicExaminations;
import com.mdtlabs.coreplatform.spiceservice.metadata.repository.FormMetaRepository;
import com.mdtlabs.coreplatform.spiceservice.metadata.repository.SymptomRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.CounselledOnRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.DiseaseCategoryRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.ExaminationRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.MedicalSuppliesRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.MenuRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.ObstetricExaminationRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.PregnancyHistoryRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.PresentingComplaintsRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.SystemicExaminationRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.service.impl.StaticDataServiceImpl;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class StaticDataServiceTest {

    @InjectMocks
    private StaticDataServiceImpl staticDataService;

    @Mock
    private FormMetaRepository formMetaRepository;

    @Mock
    private ModelMapper modelMapper;

    @Mock
    private AdminServiceApiInterface adminServiceApiInterface;

    @Mock
    private UserServiceApiInterface userServiceApiInterface;

    @Mock
    private MenuRepository menuRepository;

    @Mock
    private SymptomRepository symptomRepository;

    @Mock
    private PresentingComplaintsRepository presentingComplaintsRepository;

    @Mock
    private SystemicExaminationRepository systemicExaminationRepository;

    @Mock
    private DiseaseCategoryRepository diseaseCategoryRepository;

    @Mock
    private MedicalSuppliesRepository medicalSuppliesRepository;

    @Mock
    private CounselledOnRepository counselledOnRepository;

    @Mock
    private ExaminationRepository examinationRepository;

    @Mock
    private ObstetricExaminationRepository obstetricExaminationRepository;

    @Mock
    private PregnancyHistoryRepository pregnancyHistoryRepository;

    @Test
    void getUserStaticData() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        StaticUserDataResponseDTO mockResponse = TestDataProvider.getStaticUserDataResponseDTO();
        List<HealthFacilityDTO> healthFacilityDTOs = List.of(TestDataProvider.getHealthFacilityDTO());
        ResponseEntity<UserResponseDTO> userResponse = new ResponseEntity<UserResponseDTO>(TestDataProvider.getUserResponseDTO(), HttpStatus.OK);
        Menu menu = TestDataProvider.getMenu();

        when(adminServiceApiInterface.getHealthFacilitiesByChiefdom(CommonUtil.getAuthToken(), UserContextHolder.getUserDto().getClient(), mockResponse.getDefaultHealthFacility().getChiefdom().getId())).thenReturn(healthFacilityDTOs);
        when(adminServiceApiInterface.getHealthFacilitiesByTenants(CommonUtil.getAuthToken(), UserContextHolder.getUserDto().getClient(), UserTenantsContextHolder.get())).thenReturn(healthFacilityDTOs);
        when(userServiceApiInterface.getUserVillages(CommonUtil.getAuthToken(), UserContextHolder.getUserDto().getClient(), UserContextHolder.getUserDto().getId())).thenReturn(userResponse);
        when(menuRepository.findByRoleName(UserContextHolder.getUserDto().getRoles().get(0).getName())).thenReturn(menu);

        StaticUserDataResponseDTO actualResponse = staticDataService.getUserStaticData();
        assertNotNull(actualResponse);
    }

    @Test
    void testGetWorkflowFormDataForStaticData() {
        List<FormMeta> formMetas = null;
        List<String> ids = List.of("iccm");
        List<FormMetaDTO> formMetaDTOs = List.of(new FormMetaDTO());

        when(formMetaRepository.getFormMetaByClinicalWorkflowIds(ids, Constants.DEFAULT_FORMS)).thenReturn(formMetas);
        MetaDTO response = staticDataService.getWorkflowFormDataForStaticData(ids);
        assertNotNull(response);

        formMetas = new ArrayList<>();
        when(formMetaRepository.getFormMetaByClinicalWorkflowIds(ids, Constants.DEFAULT_FORMS)).thenReturn(formMetas);
        response = staticDataService.getWorkflowFormDataForStaticData(ids);
        assertNotNull(response);

        formMetas.add(new FormMeta());
        when(formMetaRepository.getFormMetaByClinicalWorkflowIds(ids, Constants.DEFAULT_FORMS)).thenReturn(formMetas);
        response = staticDataService.getWorkflowFormDataForStaticData(ids);
        assertNotNull(response);

    }

    @Test
    void getFormDataByFormTypeAndWorkflow() {
        FormMeta formMeta = new FormMeta();
        FormMetaDTO formMetaDTO = new FormMetaDTO();
        when(formMetaRepository.getFormMetaByFormTypeAndClinicalWorkflowName(any(), any())).thenReturn(formMeta);
        when(modelMapper.map(any(), any())).thenReturn(formMetaDTO);
        FormMetaDTO formMetaDTO1 = staticDataService.getFormDataByFormTypeAndWorkflow("", "");
        Assertions.assertNotNull(formMetaDTO1);
        when(formMetaRepository.getFormMetaByFormTypeAndClinicalWorkflowName(any(), any())).thenReturn(null);
        FormMetaDTO formMetaDTO2 = staticDataService.getFormDataByFormTypeAndWorkflow("", "");
        Assertions.assertNull(formMetaDTO2);
    }

    @Test
    void getFormDataByFormType() {
        FormMeta formMeta = new FormMeta();
        FormMetaDTO formMetaDTO = new FormMetaDTO();
        when(formMetaRepository.getFormMetaByFormType(any())).thenReturn(formMeta);
        when(modelMapper.map(any(), any())).thenReturn(formMetaDTO);
        FormMetaDTO formMetaDTO1 = staticDataService.getFormDataByFormType("");
        Assertions.assertNotNull(formMetaDTO1);
        when(formMetaRepository.getFormMetaByFormType(any())).thenReturn(null);
        FormMetaDTO formMetaDTO2 = staticDataService.getFormDataByFormType("");
        Assertions.assertNull(formMetaDTO2);
    }

    @Test
    void getMetadata() {
        List<Symptom> symptoms = List.of(new Symptom());
        List<PresentingComplaints> presentingComplaints = List.of(new PresentingComplaints());
        List<SystemicExaminations> systemicExaminations = List.of(new SystemicExaminations());
        List<DiseaseCategory> diseaseCategories = List.of(new DiseaseCategory());
        List<CounselledOn> counselledOns = List.of(new CounselledOn());
        List<ObstetricExamination> obstetricExaminations = List.of(new ObstetricExamination());
        List<Examination> examinations = List.of(new Examination());
        List<MedicalSupplies> medicalSupplies = List.of(new MedicalSupplies());
        List<PregnancyHistory> pregnancyHistories = List.of(new PregnancyHistory());
        when(symptomRepository.findAll()).thenReturn(symptoms);
        when(presentingComplaintsRepository.findByAgeCondition(any())).thenReturn(presentingComplaints);
        when(systemicExaminationRepository.findByAgeCondition(any())).thenReturn(systemicExaminations);
        when(diseaseCategoryRepository.findAllByIsActiveTrueAndIsDeletedFalse()).thenReturn(diseaseCategories);
        when(medicalSuppliesRepository.findAllByIsActiveTrueAndIsDeletedFalse()).thenReturn(medicalSupplies);
        when(counselledOnRepository.findAllByIsActiveTrueAndIsDeletedFalse()).thenReturn(counselledOns);
        when(obstetricExaminationRepository.findAllByIsActiveTrueAndIsDeletedFalse()).thenReturn(obstetricExaminations);
        when(pregnancyHistoryRepository.findAllByIsActiveTrueAndIsDeletedFalse()).thenReturn(pregnancyHistories);
        when(examinationRepository.findByAgeCondition(any())).thenReturn(examinations);
        when(symptomRepository.findByCategory(any())).thenReturn(symptoms);
        when(modelMapper.map(presentingComplaints, new TypeToken<List<PresentingComplaintsDTO>>() {}.getType()))
                .thenReturn(List.of(new PresentingComplaintsDTO()));
        when(modelMapper.map(diseaseCategories, new TypeToken<List<PresentingComplaintsDTO>>() {}.getType()))
                .thenReturn(List.of(new DiseaseCategoryDTO()));
        when(modelMapper.map(systemicExaminations, new TypeToken<List<PresentingComplaintsDTO>>() {}.getType()))
                .thenReturn(List.of(new SystemicExaminationDTO()));
        when(modelMapper.map(medicalSupplies, new TypeToken<List<PresentingComplaintsDTO>>() {}.getType()))
                .thenReturn(List.of(new MedicalSuppliesDTO()));
        when(modelMapper.map(counselledOns, new TypeToken<List<PresentingComplaintsDTO>>() {}.getType()))
                .thenReturn(List.of(new CounselledOnDTO()));
        when(modelMapper.map(examinations, new TypeToken<List<PresentingComplaintsDTO>>() {}.getType()))
                .thenReturn(List.of(new ExaminationDTO()));
        when(modelMapper.map(obstetricExaminations, new TypeToken<List<PresentingComplaintsDTO>>() {}.getType()))
                .thenReturn(List.of(new ObstetricExaminationDTO()));
        when(modelMapper.map(pregnancyHistories, new TypeToken<List<PresentingComplaintsDTO>>() {}.getType()))
                .thenReturn(List.of(new PregnancyHistoryDTO()));
        StaticMetaDataResponseDTO staticMetaDataResponseDTO = staticDataService.getMetadata(List.of(TestConstants.SYMPTOMS,
                TestConstants.PRESENTING_COMPLAINTS_ICCM,
                TestConstants.SYSTEMIC_EXAMINATION_ABOVE_5Y,
                TestConstants.SYSTEMIC_EXAMINATION_UNDER_5Y,
                TestConstants.DIAGNOSIS,
                TestConstants.MEDICAL_SUPPLIES,
                TestConstants.COUNSELLED_ON,
                TestConstants.EXAMINATION_UNDER_2M,
                TestConstants.EXAMINATION_UNDER_5Y,
                TestConstants.SYSTEMIC_EXAMINATION_PNC_MOTHER,
                TestConstants.SYSTEMIC_EXAMINATION_PNC_BABY,
                TestConstants.PRESENTING_COMPLAINTS_ANC,
                TestConstants.PRESENTING_COMPLAINTS_PNC_BABY,
                TestConstants.PRESENTING_COMPLAINTS_PNC_MOTHER,
                TestConstants.OBSTETRIC_EXAMINATION_ANC,
                TestConstants.PREGNANCY_HISTORY));
        Assertions.assertNotNull(staticMetaDataResponseDTO);
    }

}

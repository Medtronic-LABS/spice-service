package com.mdtlabs.coreplatform.spiceservice.staticdata.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;
import com.mdtlabs.coreplatform.spiceservice.common.dto.AssessmentDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.EncounterDetailsDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.FormMetaDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.FormVersionRefDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.EnrollmentRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.HouseholdDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.HouseholdMemberDTO;
import com.mdtlabs.coreplatform.spiceservice.common.model.FormDefinition;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.FormDefinitionRepository;

/** UHIS-3826 (WB1-B8): the phone is told which published version each form is, and sends it back with records. */
class PublishedFormVersionsTest {

    private static final String ANC = "{\"time\":1,\"formLayout\":[{\"id\":\"weight\",\"viewType\":\"EditText\",\"title\":\"Weight\"}]}";

    private final FormDefinitionRepository repository = mock(FormDefinitionRepository.class);
    private final PublishedFormVersions versions = new PublishedFormVersions(repository, new WorkflowBuilderFeature(true));

    private static FormDefinition published(String formType, long id, int version, String json) {
        FormDefinition row = new FormDefinition();
        row.setId(id);
        row.setFormType(formType);
        row.setVersion(version);
        row.setStatus(FormDefinition.STATUS_PUBLISHED);
        row.setHash(WorkflowVersionService.hash(ClinicalFormAdminService.parse(json, "test")));
        return row;
    }

    private static FormMetaDTO form(String formType, String json) {
        return new FormMetaDTO(json, formType);
    }

    @Test
    void aFormThatIsItsPublishedVersionCarriesItsIdAndVersion() {
        when(repository.findByFormTypeInAndStatusAndIsDeletedFalse(any(), eq(FormDefinition.STATUS_PUBLISHED)))
                .thenReturn(List.of(published("anc", 41L, 3, ANC)));
        // the same form with another save time is still the same version
        FormMetaDTO anc = form("anc", ANC.replace("\"time\":1", "\"time\":99"));

        versions.attach(List.of(anc));

        assertEquals(41L, anc.getDefinitionId());
        assertEquals(3, anc.getDefinitionVersion());
        // the one value the app keeps and sends back (UHIS-3836), instead of the last changed time
        assertEquals(3L, anc.getVersion());
    }

    @Test
    void aFormChangedOutsideTheBuilderOrNeverVersionedCarriesNone() {
        when(repository.findByFormTypeInAndStatusAndIsDeletedFalse(any(), eq(FormDefinition.STATUS_PUBLISHED)))
                .thenReturn(List.of(published("anc", 41L, 3, ANC)));
        FormMetaDTO changed = form("anc", ANC.replace("Weight", "Body weight"));
        changed.setVersion(1796120130123L);
        FormMetaDTO other = form("householdRegistration", "{\"formLayout\":[]}");
        FormMetaDTO broken = form("anc", "not json");

        versions.attach(List.of(changed, other, broken));

        assertNull(changed.getDefinitionId());
        assertNull(changed.getDefinitionVersion());
        assertEquals(1796120130123L, changed.getVersion());
        assertNull(other.getDefinitionId());
        assertNull(broken.getDefinitionId());
    }

    @Test
    void nothingToLookUpForNoForms() {
        versions.attach(List.of());
        versions.attach(null);

        verify(repository, never()).findByFormTypeInAndStatusAndIsDeletedFalse(any(), any());
    }

    private static AssessmentDTO assessmentOf(String assessmentType, Long version) {
        AssessmentDTO assessment = new AssessmentDTO();
        assessment.setAssessmentType(assessmentType);
        assessment.setVersion(version);
        assessment.setEncounter(new EncounterDetailsDTO());
        return assessment;
    }

    @ParameterizedTest
    @CsvSource({"ANC,ANC,anc", "PNC_MOTHER,pncMother,pncMother", "CHILDHOOD_VISIT,pncChild,pncChild",
            "ChildHood_Visit,pncChild,pncChild", "PWPROFILE,PWPROFILE,pwProfile"})
    void theSingleVersionTheAppSendsBecomesTheFormVersionOfTheRecord(String sentType, String lookedUp, String formType) {
        when(repository.findByFormTypeIgnoreCaseAndVersionAndStatusNotAndIsDeletedFalse(lookedUp, 3, FormDefinition.STATUS_DRAFT))
                .thenReturn(List.of(published(formType, 41L, 3, ANC)));
        AssessmentDTO assessment = assessmentOf(sentType, 3L);

        versions.resolve(assessment);

        FormVersionRefDTO ref = assessment.getEncounter().getFormVersions().get(0);
        assertEquals(formType, ref.getFormType());
        assertEquals(41L, ref.getDefinitionId());
        assertEquals(3, ref.getVersion());
    }

    @Test
    void aLastChangedTimeOrNoVersionOrAnUnknownVersionGivesNoFormVersion() {
        AssessmentDTO time = assessmentOf("ANC", 1796120130123L);
        AssessmentDTO none = assessmentOf("ANC", null);
        AssessmentDTO unknown = assessmentOf("ANC", 99L);
        AssessmentDTO noEncounter = assessmentOf("ANC", 3L);
        noEncounter.setEncounter(null);

        List.of(time, none, unknown, noEncounter).forEach(versions::resolve);

        assertNull(time.getEncounter().getFormVersions());
        assertNull(none.getEncounter().getFormVersions());
        assertNull(unknown.getEncounter().getFormVersions());
        verify(repository, times(1)).findByFormTypeIgnoreCaseAndVersionAndStatusNotAndIsDeletedFalse(any(), any(), any());
    }

    private static FormVersionRefDTO ref(String formType, Long definitionId, Integer version) {
        FormVersionRefDTO ref = new FormVersionRefDTO();
        ref.setFormType(formType);
        ref.setDefinitionId(definitionId);
        ref.setVersion(version);
        return ref;
    }

    @Test
    void aSentFormVersionIsKeptOnlyWhenItIsARealVersionAndIsRebuiltFromItsRow() {
        when(repository.findByFormTypeIgnoreCaseAndVersionAndStatusNotAndIsDeletedFalse("anc", 2, FormDefinition.STATUS_DRAFT))
                .thenReturn(List.of(published("anc", 41L, 2, ANC)));
        AssessmentDTO assessment = assessmentOf("ANC", 3L);
        // a made-up id, the same form twice, a version that does not exist, an empty entry and one without a version
        assessment.getEncounter().setFormVersions(java.util.Arrays.asList(ref("anc", 999L, 2), ref("ANC", 41L, 2),
                ref("pncMother", null, 77), null, ref("anc", null, null)));

        versions.resolve(assessment);

        List<FormVersionRefDTO> kept = assessment.getEncounter().getFormVersions();
        assertEquals(1, kept.size());
        assertEquals("anc", kept.get(0).getFormType());
        assertEquals(41L, kept.get(0).getDefinitionId(), "the id comes from the version's row, never from the request");
        assertEquals(2, kept.get(0).getVersion());
    }

    @Test
    void sentFormVersionsThatAreAllUnknownGiveWayToTheVersionTheAppSends() {
        when(repository.findByFormTypeIgnoreCaseAndVersionAndStatusNotAndIsDeletedFalse("ANC", 3, FormDefinition.STATUS_DRAFT))
                .thenReturn(List.of(published("anc", 41L, 3, ANC)));
        AssessmentDTO assessment = assessmentOf("ANC", 3L);
        assessment.getEncounter().setFormVersions(List.of(ref("anc", 5L, 77)));

        versions.resolve(assessment);

        assertEquals(List.of(3), assessment.getEncounter().getFormVersions().stream().map(FormVersionRefDTO::getVersion).toList());
    }

    @Test
    void onlyTheFirstTwentySentFormVersionsAreLookedAt() {
        AssessmentDTO assessment = assessmentOf("ANC", null);
        assessment.getEncounter().setFormVersions(java.util.stream.IntStream.range(0, 1000)
                .mapToObj(i -> ref("form" + i, null, 1)).toList());

        versions.resolve(assessment);

        verify(repository, times(PublishedFormVersions.MAX_SENT))
                .findByFormTypeIgnoreCaseAndVersionAndStatusNotAndIsDeletedFalse(any(), any(), any());
        assertNull(assessment.getEncounter().getFormVersions());
    }

    @Test
    void whileTheBuilderIsOffNoFormVersionIsRecordedOrGivenToPhones() {
        PublishedFormVersions off = new PublishedFormVersions(repository, new WorkflowBuilderFeature(false));
        AssessmentDTO assessment = assessmentOf("ANC", 3L);
        assessment.getEncounter().setFormVersions(List.of(ref("anc", 41L, 3)));
        FormMetaDTO anc = form("anc", ANC);

        off.resolve(assessment);
        off.attach(List.of(anc));

        assertNull(assessment.getEncounter().getFormVersions());
        assertNull(anc.getVersion());
        verify(repository, never()).findByFormTypeIgnoreCaseAndVersionAndStatusNotAndIsDeletedFalse(any(), any(), any());
        verify(repository, never()).findByFormTypeInAndStatusAndIsDeletedFalse(any(), any());
    }

    @Test
    void aFailedLookupDoesNotStopTheRecord() {
        when(repository.findByFormTypeIgnoreCaseAndVersionAndStatusNotAndIsDeletedFalse(any(), any(), any()))
                .thenThrow(new IllegalStateException("database down"));
        AssessmentDTO assessment = assessmentOf("ANC", 3L);

        assertDoesNotThrow(() -> versions.resolve(assessment));

        assertNull(assessment.getEncounter().getFormVersions());
    }

    @Test
    void theRecordsFormVersionsAreReadAndForwarded() throws Exception {
        ObjectMapper json = JsonMapper.builder().configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false).build();
        EncounterDetailsDTO sent = json.readValue(
                "{\"formVersions\":[{\"formType\":\"anc\",\"definitionId\":41,\"version\":3}]}", EncounterDetailsDTO.class);

        String forwarded = json.writeValueAsString(sent);

        EncounterDetailsDTO atFhirMapper = json.readValue(forwarded, EncounterDetailsDTO.class);
        assertEquals("anc", atFhirMapper.getFormVersions().get(0).getFormType());
        assertEquals(3, atFhirMapper.getFormVersions().get(0).getVersion());
        assertNull(json.readValue("{}", EncounterDetailsDTO.class).getFormVersions());
    }

    private static FormVersionRefDTO sentRef(String formType, Long definitionId, Integer version) {
        FormVersionRefDTO ref = new FormVersionRefDTO();
        ref.setFormType(formType);
        ref.setDefinitionId(definitionId);
        ref.setVersion(version);
        return ref;
    }

    @Test
    void aHouseholdAndItsMembersKeepTheRegistrationVersionsTheyWereCapturedOn() {
        when(repository.findByFormTypeIgnoreCaseAndVersionAndStatusNotAndIsDeletedFalse("household_registration", 3,
                FormDefinition.STATUS_DRAFT)).thenReturn(List.of(published("household_registration", 70L, 3, ANC)));
        when(repository.findByFormTypeIgnoreCaseAndVersionAndStatusNotAndIsDeletedFalse("household_member_registration", 4,
                FormDefinition.STATUS_DRAFT)).thenReturn(List.of(published("household_member_registration", 80L, 4, ANC)));
        HouseholdMemberDTO member = new HouseholdMemberDTO();
        member.setFormVersions(List.of(sentRef("household_member_registration", 999L, 4)));
        HouseholdDTO household = new HouseholdDTO();
        household.setFormVersions(List.of(sentRef("household_registration", null, 3)));
        household.setHouseholdMembers(List.of(member));

        versions.resolve(household);

        assertEquals(70L, household.getFormVersions().get(0).getDefinitionId());
        assertEquals(3, household.getFormVersions().get(0).getVersion());
        // the id comes from our version row, never from the phone
        assertEquals(80L, member.getFormVersions().get(0).getDefinitionId());
    }

    @Test
    void aRegistrationWithAnUnknownVersionOrNoneIsSavedWithoutOne() {
        HouseholdMemberDTO unknown = new HouseholdMemberDTO();
        unknown.setFormVersions(List.of(sentRef("household_member_registration", null, 77)));
        HouseholdMemberDTO none = new HouseholdMemberDTO();
        HouseholdDTO household = new HouseholdDTO();
        household.setHouseholdMembers(List.of(unknown, none));

        assertDoesNotThrow(() -> versions.resolve(household));

        assertNull(household.getFormVersions());
        assertNull(unknown.getFormVersions());
        assertNull(none.getFormVersions());
        assertDoesNotThrow(() -> versions.resolve((HouseholdDTO) null));
        assertDoesNotThrow(() -> versions.resolve((HouseholdMemberDTO) null));
    }

    @Test
    void withTheBuilderOffNoRegistrationVersionIsKept() {
        PublishedFormVersions off = new PublishedFormVersions(repository, new WorkflowBuilderFeature(false));
        HouseholdMemberDTO member = new HouseholdMemberDTO();
        member.setFormVersions(List.of(sentRef("household_member_registration", 80L, 4)));

        off.resolve(member);

        assertNull(member.getFormVersions());
        verify(repository, never()).findByFormTypeIgnoreCaseAndVersionAndStatusNotAndIsDeletedFalse(any(), any(), any());
    }

    @Test
    void anEnrollmentKeepsTheVersionItWasCapturedOnWithTheIdFromOurRow() {
        when(repository.findByFormTypeIgnoreCaseAndVersionAndStatusNotAndIsDeletedFalse("enrollment", 2,
                FormDefinition.STATUS_DRAFT)).thenReturn(List.of(published("enrollment", 90L, 2, ANC)));
        EnrollmentRequestDTO enrollment = new EnrollmentRequestDTO();
        enrollment.setFormVersions(List.of(sentRef("enrollment", 999L, 2)));

        versions.resolve(enrollment);

        assertEquals(1, enrollment.getFormVersions().size());
        assertEquals("enrollment", enrollment.getFormVersions().get(0).getFormType());
        assertEquals(90L, enrollment.getFormVersions().get(0).getDefinitionId());
        assertEquals(2, enrollment.getFormVersions().get(0).getVersion());
    }

    @Test
    void anEnrollmentWithAnUnknownVersionOrNoneOrTheBuilderOffIsSavedWithoutOne() {
        EnrollmentRequestDTO unknown = new EnrollmentRequestDTO();
        unknown.setFormVersions(List.of(sentRef("enrollment", null, 77)));
        EnrollmentRequestDTO none = new EnrollmentRequestDTO();

        versions.resolve(unknown);
        versions.resolve(none);

        assertNull(unknown.getFormVersions());
        assertNull(none.getFormVersions());
        assertDoesNotThrow(() -> versions.resolve((EnrollmentRequestDTO) null));

        PublishedFormVersions off = new PublishedFormVersions(repository, new WorkflowBuilderFeature(false));
        EnrollmentRequestDTO whileOff = new EnrollmentRequestDTO();
        whileOff.setFormVersions(List.of(sentRef("enrollment", 90L, 2)));
        org.mockito.Mockito.clearInvocations(repository);
        off.resolve(whileOff);
        assertNull(whileOff.getFormVersions());
        verify(repository, never()).findByFormTypeIgnoreCaseAndVersionAndStatusNotAndIsDeletedFalse(any(), any(), any());
    }
}

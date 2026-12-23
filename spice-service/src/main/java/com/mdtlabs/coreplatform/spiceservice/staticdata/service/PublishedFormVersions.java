package com.mdtlabs.coreplatform.spiceservice.staticdata.service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;
import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.common.dto.AssessmentDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.FormMetaDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.FormVersionRefDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.EnrollmentRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.HouseholdDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.HouseholdMemberDTO;
import com.mdtlabs.coreplatform.spiceservice.common.model.FormDefinition;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.FormDefinitionRepository;

/**
 * UHIS-3826 (WB1-B8): tells the phone which published version each form it downloads is, so it can send that version
 * back with every record captured on it. Only a form whose live copy is exactly its published Workflow Builder version
 * (same content hash) gets one: a form never opened in the builder, or changed outside it since, gets none, and the
 * phone then sends records without a version, as before.
 */
@Component
public class PublishedFormVersions {

    /**
     * The assessment types the app does not name after their form (RMNCH.getMenuName in the app); every other one is the
     * form type in capitals, for example {@code ANC}, {@code PWPROFILE}, {@code FAMILY_PLANNING}.
     */
    private static final Map<String, String> FORM_OF_ASSESSMENT = Map.of(
            Constants.PNC_MOTHER, "pncMother",
            Constants.CHILDHOOD_VISIT, "pncChild");

    /** At most this many form versions sent with one record are looked at; a real record names one or two forms. */
    static final int MAX_SENT = 20;

    private final FormDefinitionRepository repository;
    private final WorkflowBuilderFeature workflowBuilder;

    public PublishedFormVersions(FormDefinitionRepository repository, WorkflowBuilderFeature workflowBuilder) {
        this.repository = repository;
        this.workflowBuilder = workflowBuilder;
    }

    /**
     * Sets {@code definitionId} and {@code definitionVersion} on each form that has a matching published version, and
     * makes {@code version}, the one value the phone keeps and sends back (UHIS-3836), that version number. Nothing is
     * set while the Workflow Builder is off, so phones get the forms as before it.
     */
    public void attach(List<FormMetaDTO> forms) {
        if (Objects.isNull(forms) || forms.isEmpty() || !workflowBuilder.isEnabled()) {
            return;
        }
        List<String> types = forms.stream().map(FormMetaDTO::getFormType).filter(Objects::nonNull).distinct().toList();
        if (types.isEmpty()) {
            return;
        }
        Map<String, FormDefinition> published = repository
                .findByFormTypeInAndStatusAndIsDeletedFalse(types, FormDefinition.STATUS_PUBLISHED).stream()
                .collect(Collectors.toMap(FormDefinition::getFormType, Function.identity(), (a, b) -> a));
        for (FormMetaDTO form : forms) {
            FormDefinition live = published.get(form.getFormType());
            if (Objects.nonNull(live) && Objects.nonNull(live.getHash()) && live.getHash().equals(hashOf(form.getFormInput()))) {
                form.setDefinitionId(live.getId());
                form.setDefinitionVersion(live.getVersion());
                form.setVersion(live.getVersion().longValue());
            }
        }
    }

    /**
     * UHIS-3836: the phone sends one {@code version} next to the {@code assessmentType} (see
     * {@link #FORM_OF_ASSESSMENT}).
     * Turns it into {@code encounter.formVersions}, which fhir-mapper stores on the record. Form versions the record
     * already carries are kept only when each names a published or earlier version of its form, one per form, with the
     * id taken from that version (never from the request); when none does, the {@code version} is used. A version that
     * is not a published or earlier version of that form (for example the last changed time of a form never opened in
     * the builder) is left out. While the Workflow Builder is off no version is recorded, as before it. Never stops the
     * record from being saved.
     */
    public void resolve(AssessmentDTO assessment) {
        if (Objects.isNull(assessment) || Objects.isNull(assessment.getEncounter())) {
            return;
        }
        if (!workflowBuilder.isEnabled()) {
            assessment.getEncounter().setFormVersions(null);
            return;
        }
        List<FormVersionRefDTO> sent = assessment.getEncounter().getFormVersions();
        if (Objects.nonNull(sent) && !sent.isEmpty()) {
            List<FormVersionRefDTO> known = known(sent);
            assessment.getEncounter().setFormVersions(known.isEmpty() ? null : known);
            if (!known.isEmpty()) {
                return;
            }
        }
        if (Objects.isNull(assessment.getVersion()) || Objects.isNull(assessment.getAssessmentType())
                || assessment.getAssessmentType().isBlank()
                || assessment.getVersion() < 1 || assessment.getVersion() > Integer.MAX_VALUE) {
            return;
        }
        String type = assessment.getAssessmentType().trim();
        String formType = FORM_OF_ASSESSMENT.getOrDefault(type.toUpperCase(Locale.ROOT), type);
        try {
            repository.findByFormTypeIgnoreCaseAndVersionAndStatusNotAndIsDeletedFalse(formType, assessment.getVersion().intValue(), FormDefinition.STATUS_DRAFT).stream().findFirst()
                    .ifPresent(row -> assessment.getEncounter().setFormVersions(List.of(refOf(row))));
        } catch (RuntimeException e) {
            Logger.logError("The form version of the record could not be read; saving it without one", e);
        }
    }

    /**
     * UHIS-3826 (PRD UC-07): household and member registrations keep the form version they were captured on too. The
     * versions sent with the household and with each of its members are checked as for an assessment (see
     * {@link #checked(List)}). Never stops the record from being saved.
     */
    public void resolve(HouseholdDTO household) {
        if (Objects.isNull(household)) {
            return;
        }
        household.setFormVersions(orNull(checked(household.getFormVersions())));
        if (Objects.nonNull(household.getHouseholdMembers())) {
            household.getHouseholdMembers().forEach(this::resolve);
        }
    }

    /**
     * Keeps on an NCD enrollment only the versions it was really captured on, with the definition id from our rows
     * (UHIS-3826, PRD UC-07); none while the builder is off.
     */
    public void resolve(EnrollmentRequestDTO enrollment) {
        if (Objects.nonNull(enrollment)) {
            enrollment.setFormVersions(orNull(checked(enrollment.getFormVersions())));
        }
    }

    /** As {@link #resolve(HouseholdDTO)}, for one member. */
    public void resolve(HouseholdMemberDTO member) {
        if (Objects.nonNull(member)) {
            member.setFormVersions(orNull(checked(member.getFormVersions())));
        }
    }

    /**
     * The sent form versions that name a published or earlier version of their form (see {@link #known(List)}), or
     * none when nothing was sent or the Workflow Builder is off.
     */
    List<FormVersionRefDTO> checked(List<FormVersionRefDTO> sent) {
        if (Objects.isNull(sent) || sent.isEmpty() || !workflowBuilder.isEnabled()) {
            return List.of();
        }
        return known(sent);
    }

    /** A record without form versions sends none at all (null), as before versioning. */
    private static List<FormVersionRefDTO> orNull(List<FormVersionRefDTO> refs) {
        return refs.isEmpty() ? null : refs;
    }

    /**
     * The sent form versions that name a published or earlier version of their form, one per form, rebuilt from that
     * version's row. Only the first {@link #MAX_SENT} are looked at.
     */
    private List<FormVersionRefDTO> known(List<FormVersionRefDTO> sent) {
        List<FormVersionRefDTO> out = new ArrayList<>();
        Set<String> forms = new HashSet<>();
        try {
            for (FormVersionRefDTO ref : sent.stream().limit(MAX_SENT).toList()) {
                if (Objects.isNull(ref) || Objects.isNull(ref.getFormType()) || ref.getFormType().isBlank()
                        || Objects.isNull(ref.getVersion()) || ref.getVersion() < 1
                        || !forms.add(ref.getFormType().trim().toLowerCase(Locale.ROOT))) {
                    continue;
                }
                repository.findByFormTypeIgnoreCaseAndVersionAndStatusNotAndIsDeletedFalse(ref.getFormType().trim(),
                        ref.getVersion(), FormDefinition.STATUS_DRAFT).stream().findFirst()
                        .ifPresent(row -> out.add(refOf(row)));
            }
        } catch (RuntimeException e) {
            Logger.logError("The form versions sent with the record could not be checked; saving it without them", e);
            return List.of();
        }
        return out;
    }

    private static FormVersionRefDTO refOf(FormDefinition row) {
        FormVersionRefDTO ref = new FormVersionRefDTO();
        ref.setFormType(row.getFormType());
        ref.setDefinitionId(row.getId());
        ref.setVersion(row.getVersion());
        return ref;
    }

    private static String hashOf(String formInput) {
        if (Objects.isNull(formInput)) {
            return null;
        }
        try {
            return WorkflowVersionService.hash(ClinicalFormAdminService.parse(formInput, "The form"));
        } catch (RuntimeException _) {
            return null;
        }
    }
}

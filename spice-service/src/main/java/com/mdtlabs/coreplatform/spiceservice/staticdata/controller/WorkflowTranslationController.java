package com.mdtlabs.coreplatform.spiceservice.staticdata.controller;

import java.io.IOException;
import java.io.InputStream;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.spiceservice.common.dto.WorkflowDraftDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.WorkflowTranslationImportDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.WorkflowTranslationSaveRequestDTO;
import com.mdtlabs.coreplatform.spiceservice.common.dto.WorkflowTranslationsDTO;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessCode;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessResponse;
import com.mdtlabs.coreplatform.spiceservice.staticdata.service.WorkflowBuilderFeature;
import com.mdtlabs.coreplatform.spiceservice.staticdata.service.WorkflowTranslationService;

/**
 * UHIS-3823 (WB1-B5): translations of a workflow's texts into Bangla: list, save into the draft, Excel download and
 * upload. 404 while {@code config.version.enabled} is off.
 */
@RestController
@RequestMapping("/workflow-builder/workflows/{key}/translations")
public class WorkflowTranslationController {

    static final MediaType XLSX = MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final WorkflowTranslationService service;
    private final WorkflowBuilderFeature feature;

    public WorkflowTranslationController(WorkflowTranslationService service, WorkflowBuilderFeature feature) {
        this.service = service;
        this.feature = feature;
    }

    /** Every text of the working forms with its Bangla and status (DONE, MISSING, OUTDATED), and the coverage. */
    @GetMapping
    public SuccessResponse<WorkflowTranslationsDTO> list(@PathVariable("key") String key) {
        feature.requireEnabled();
        return new SuccessResponse<>(SuccessCode.GET_META_DATA, service.list(key), HttpStatus.OK);
    }

    /**
     * Saves Bangla texts and reviewed marks into the draft. Body:
     * {@code {"items": [{"key": "anc|weight|title", "bn": "..."}], "reviewed": ["anc|bp|hint"], "baseVersion": 3}}.
     */
    @PutMapping
    public SuccessResponse<WorkflowDraftDTO> save(@PathVariable("key") String key,
                                                  @RequestBody WorkflowTranslationSaveRequestDTO request) {
        feature.requireEnabled();
        return new SuccessResponse<>(SuccessCode.GET_META_DATA, service.save(key, request), HttpStatus.OK);
    }

    /** The texts as an Excel file to translate offline. */
    @GetMapping("/export")
    public ResponseEntity<byte[]> export(@PathVariable("key") String key) {
        feature.requireEnabled();
        byte[] file = service.export(key);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(key + "-translations.xlsx").build().toString())
                .contentType(XLSX)
                .body(file);
    }

    /**
     * Checks an uploaded translation file ({@code apply=false}, the default) or applies its new and changed Bangla
     * texts to the draft ({@code apply=true}). Multipart field {@code file}.
     */
    @PostMapping(value = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public SuccessResponse<WorkflowTranslationImportDTO> importFile(@PathVariable("key") String key,
                                                                    @RequestParam("file") MultipartFile file,
                                                                    @RequestParam(value = "apply", defaultValue = "false") boolean apply,
                                                                    @RequestParam(value = "baseVersion", required = false) Integer baseVersion) {
        feature.requireEnabled();
        try (InputStream in = file.getInputStream()) {
            return new SuccessResponse<>(SuccessCode.GET_META_DATA, service.importFile(key, in, apply, baseVersion), HttpStatus.OK);
        } catch (IOException _) {
            throw new BadRequestException(23200, "Upload rejected: the file could not be read.");
        }
    }
}

package com.mdtlabs.coreplatform.adminservice.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.mdtlabs.coreplatform.adminservice.message.SuccessCode;
import com.mdtlabs.coreplatform.adminservice.message.SuccessResponse;
import com.mdtlabs.coreplatform.adminservice.service.VillageService;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Village;

/**
 * <p>
 * The VillageController class is a REST controller that handles requests related to uploading village
 * data from a file.
 * </p>
 *
 * @author Divya S
 */
@RestController
@RequestMapping()
public class VillageController {

    @Autowired
    private VillageService villageService;

    /**
     * <p>
     * The function `uploadVillage` in a Java controller class handles the uploading of a file containing
     * village data and returns a success response.
     * </p>
     *
     * @param multipartFile The `multipartFile` parameter is of type `MultipartFile` and represents the
     *                      file that is being uploaded. It is annotated with `@RequestParam` to indicate that it is a request
     *                      parameter and should be obtained from the request's multipart form data.
     * @return The method is returning a SuccessResponse object with a list of Village objects.
     */
    @PostMapping("/region/upload-file")
    public SuccessResponse<List<Village>> uploadVillage(@RequestParam("villages") MultipartFile multipartFile) {
        villageService.uploadFile(multipartFile);
        return new SuccessResponse<>(SuccessCode.FILE_UPLOAD, HttpStatus.OK);
    }

    /**
     * <p>
     * The function `downloadVillage` is a POST request handler that downloads a file and returns a success
     * response with the file bytes.
     * </p>
     *
     * @return The method is returning a SuccessResponse object with a byte array and HttpStatus.OK.
     */
    @PostMapping("/region/download-file")
    public SuccessResponse<byte[]> downloadVillage() {
        byte[] bytes = villageService.downloadFile();
        return new SuccessResponse<>(SuccessCode.FILE_DOWNLOAD, bytes, HttpStatus.OK);
    }
}

package com.mdtlabs.coreplatform.adminservice.service;

import org.springframework.web.multipart.MultipartFile;

/**
 * <p>
 * The VillageServiceImpl class is a service implementation that handles the uploading and downloading of a file.
 * </p>
 *
 * @author Divya S
 */
public interface VillageService {


    /**
     * <p>
     * The function `uploadFile` reads an Excel file, extracts data from it, and saves the data into a
     * database.
     * </p>
     *
     * @param multipartFile The "multipartFile" parameter is of type MultipartFile, which is a Spring framework class used
     *                      for handling file uploads. It represents a file that has been uploaded by a user through a form
     *                      or API request. In this code snippet, the "file" parameter is used to read the contents of the
     *                      uploaded
     */
    void uploadFile(MultipartFile multipartFile);

    /**
     * <p>
     * The function "downloadFile" returns a byte array.
     * </p>
     *
     * @return A byte array is being returned.
     */
    byte[] downloadFile(Long countryId);
}

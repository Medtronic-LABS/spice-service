package com.mdtlabs.coreplatform.cqlservice.util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

import ca.uhn.fhir.context.FhirContext;
import ca.uhn.fhir.context.FhirVersionEnum;
import ca.uhn.fhir.rest.client.api.IGenericClient;
import ca.uhn.fhir.rest.client.interceptor.SimpleRequestHeaderInterceptor;
import org.cqframework.cql.cql2elm.CqlCompilerOptions;
import org.cqframework.cql.cql2elm.LibraryManager;
import org.cqframework.cql.cql2elm.ModelManager;
import org.cqframework.cql.cql2elm.StringLibrarySourceProvider;
import org.cqframework.cql.cql2elm.quick.FhirLibrarySourceProvider;
import org.hl7.fhir.r4.model.Bundle;
import org.opencds.cqf.fhir.utility.DirectoryBundler;
import org.springframework.stereotype.Component;

import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;
import com.mdtlabs.coreplatform.cqlservice.constants.CqlConstants;

/**
 * <p>
 * The CqlUtils class provides methods to manipulate the cql files.
 * </p>
 *
 * @author Vishwaeaswaran M created at May 21, 2024.
 */
@Component
public class CqlUtils {

    private static FhirContext fhirContext = null;

    /** Default HAPI client pool size; matches fhir-mapper's FHIR_CLIENT_MAX_CONCURRENT_REQUESTS default. */
    private static final int DEFAULT_FHIR_CLIENT_POOL_SIZE = 80;

    private CqlUtils() {
    }

    /**
     * <p>
     * This method is used to create a new FHIR context.
     * </p>
     *
     * @return the new FHIR context.
     */
    public static FhirContext getFhirContext() {
        if (Objects.isNull(fhirContext)) {
            fhirContext = FhirContext.forCached(FhirVersionEnum.R4);
            // Align HAPI's Apache HttpClient 4.x pool with the platform default
            // (and FHIR_CLIENT_MAX_CONCURRENT_REQUESTS when set). HAPI's built-in
            // defaults (~20) are too small for concurrent FHIR traffic.
            int poolSize = resolveFhirClientPoolSize();
            fhirContext.getRestfulClientFactory().setPoolMaxTotal(poolSize);
            fhirContext.getRestfulClientFactory().setPoolMaxPerRoute(poolSize);
        }
        return fhirContext;
    }

    private static int resolveFhirClientPoolSize() {
        return parseFhirClientPoolSize(System.getenv("FHIR_CLIENT_MAX_CONCURRENT_REQUESTS"));
    }

    static int parseFhirClientPoolSize(String configured) {
        if (configured == null || configured.isBlank()) {
            return DEFAULT_FHIR_CLIENT_POOL_SIZE;
        }
        try {
            return Integer.parseInt(configured.trim());
        } catch (NumberFormatException _) {
            return DEFAULT_FHIR_CLIENT_POOL_SIZE;
        }
    }

    /**
     * <p>
     * This method is used to create a new FHIR client instance.
     * </p>
     *
     * @param url         The URL to connect to the Fhir server.
     * @param clientValue The client value for the header.
     * @param token       The token to use for authentication.
     * @return the new FHIR client instance.
     */
    public static IGenericClient getFhirClient(String url, String clientValue, String token) {
        FhirContext fhirContext = getFhirContext();
        // Create a FHIR client
        IGenericClient client = fhirContext.newRestfulGenericClient(url);
        client.registerInterceptor(new SimpleRequestHeaderInterceptor(Constants.CLIENT, clientValue));
        client.registerInterceptor(new SimpleRequestHeaderInterceptor(Constants.AUTHORIZATION, token));
        return client;
    }

    /**
     * Get id value form history URL
     *
     * @param url Reference History URL
     * @return Id value
     */
    public static String getIdFromHistoryUrl(String url) {
        String[] paths = url.split(CqlConstants.FHIR_HISTORY_ID_REGEX)[Constants.ZERO].split(Constants.FORWARD_SLASH);
        return paths[paths.length - Constants.ONE];
    }

    /**
     * Get id value form Reference
     *
     * @param reference Reference
     * @return Id value
     */
    public static String getIdFromReference(String reference) {
        String[] referencePaths = reference.split(Constants.FORWARD_SLASH);
        return referencePaths[referencePaths.length - Constants.ONE];
    }

    /**
     * <p>
     * This method is used to get the terminology resource bundle.
     * </p>
     *
     * @return the terminology resource bundle.
     */
    public static Bundle getTerminologyResourceBundle(String valuesetPath) {
        Logger.logInfo("Start to fetch Terminology Resources Bundle");
        DirectoryBundler bundler = new DirectoryBundler(getFhirContext());
        return (Bundle) bundler.bundle(valuesetPath);
    }

    /**
     * <p>
     * This method is used to get the cql files.
     * </p>
     *
     * @return list of cql files content.
     */
    public static List<String> getCqlFiles(String cqlPath) {
        Logger.logInfo("Start to fetch CQL Files");
        try (Stream<Path> stream = Files.list(Paths.get(cqlPath))) {
            return stream.filter(filePath -> filePath.toFile().getName().endsWith(CqlConstants.CQL_EXTENSION))
                    .map(CqlUtils::readAllBytesToString)
                    .filter(content -> Objects.nonNull(content) && !content.isEmpty()).toList();
        } catch (Exception _) {
            throw new DataNotFoundException(1051);
        }
    }

    /**
     * <p>
     * This method is used to create a LibraryManager that translates the given CQL libraries.
     * Compiled libraries are cached by the manager, so it should be reused across evaluations.
     * </p>
     *
     * @param libraries the CQL source of the libraries to load.
     * @return the library manager.
     */
    public static LibraryManager buildLibraryManager(List<String> libraries) {
        LibraryManager libraryManager = new LibraryManager(new ModelManager(), CqlCompilerOptions.defaultOptions());
        libraryManager.getLibrarySourceLoader().registerProvider(new StringLibrarySourceProvider(libraries));
        // Fallback for FHIRHelpers and other libraries shipped with the translator
        libraryManager.getLibrarySourceLoader().registerProvider(new FhirLibrarySourceProvider());
        return libraryManager;
    }

    /**
     * <p>
     * This method is reads all content from the specified file path.
     * </p>
     *
     * @param filePath the path to read the file.
     * @return the content of the specified file.
     */
    private static String readAllBytesToString(Path filePath) {
        String content = "";
        try {
            content = new String(Files.readAllBytes(filePath));
        } catch (IOException e) {
            Logger.logError(e.getMessage());
        }
        return content;
    }
}

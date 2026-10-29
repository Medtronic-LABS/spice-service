FROM eclipse-temurin:25-jre-jammy
ARG GIT_SHA=unknown
LABEL org.opencontainers.image.revision=$GIT_SHA
ENV GIT_COMMIT=$GIT_SHA
ADD target/*.jar admin-service
# JVM memory & failure-handling flags (UHIS-2981 P2-4), same layer and style as fhir-mapper/Dockerfile.
#   - ExitOnOutOfMemoryError: after a Java heap OutOfMemoryError in any thread the JVM exits, so Docker/Kubernetes restart
#     the container, instead of a half-dead JVM that keeps accepting requests (a Tomcat Poller thread that dies of an OOM
#     leaves the pod up but unresponsive). It does not prevent OOM and does not help against a container-level OOM kill.
#   - MaxRAMPercentage=60: the heap may use 60% of the container memory limit. The rest covers metaspace, thread stacks,
#     code cache, direct buffers and GC structures; measured here, a 512 MB heap ran at about 880 MB RSS and a 1.5 GB
#     heap at about 2.3 GB, so 75% would exceed a 2 GiB limit under a large upload. Without a container memory limit the
#     percentage applies to the host RAM, so deployments should set one. An explicit -Xmx in JAVA_TOOL_OPTIONS still wins
#     over MaxRAMPercentage.
ENTRYPOINT ["java", \
    "-XX:MaxRAMPercentage=60.0", \
    "-XX:+ExitOnOutOfMemoryError", \
    "-jar", "admin-service"]
EXPOSE 80

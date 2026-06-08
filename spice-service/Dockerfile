FROM eclipse-temurin:21-jdk-jammy
ARG GIT_SHA=unknown
LABEL org.opencontainers.image.revision=$GIT_SHA
ENV GIT_COMMIT=$GIT_SHA
ADD target/*.jar spice-service
ENTRYPOINT ["java", "-jar","spice-service"]
EXPOSE 80

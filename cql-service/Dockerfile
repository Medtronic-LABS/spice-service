FROM eclipse-temurin:25-jre-jammy
ARG GIT_SHA=unknown
LABEL org.opencontainers.image.revision=$GIT_SHA
ENV GIT_COMMIT=$GIT_SHA
ADD target/*.jar cql-service
ENTRYPOINT ["java", "-jar","cql-service"]
EXPOSE 80

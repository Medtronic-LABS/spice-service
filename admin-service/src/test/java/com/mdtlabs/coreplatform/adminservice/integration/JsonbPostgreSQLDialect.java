package com.mdtlabs.coreplatform.adminservice.integration;

import org.hibernate.boot.model.TypeContributions;
import org.hibernate.dialect.PostgreSQLDialect;
import org.hibernate.service.ServiceRegistry;
import org.hibernate.type.SqlTypes;
import org.hibernate.type.descriptor.sql.internal.DdlTypeImpl;

/**
 * Test dialect that lets Hibernate's schema generation create the {@code jsonb} columns of the entities that
 * map them with a custom JSON type and no explicit column definition (production uses hand-written SQL scripts).
 */
public class JsonbPostgreSQLDialect extends PostgreSQLDialect {

    private static final String JSONB = "jsonb";

    @Override
    public void contributeTypes(TypeContributions typeContributions, ServiceRegistry serviceRegistry) {
        super.contributeTypes(typeContributions, serviceRegistry);
        typeContributions.getTypeConfiguration().getDdlTypeRegistry()
                .addDescriptor(new DdlTypeImpl(SqlTypes.OTHER, JSONB, this));
    }
}

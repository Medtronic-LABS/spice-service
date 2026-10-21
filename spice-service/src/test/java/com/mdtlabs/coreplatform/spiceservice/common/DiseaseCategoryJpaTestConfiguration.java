package com.mdtlabs.coreplatform.spiceservice.common;

import java.lang.reflect.Field;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.HashSet;
import java.util.List;
import java.util.Properties;
import java.util.Set;

import javax.sql.DataSource;

import org.hibernate.boot.model.TypeContributions;
import org.hibernate.dialect.PostgreSQLDialect;
import org.hibernate.service.ServiceRegistry;
import org.hibernate.type.SqlTypes;
import org.hibernate.type.descriptor.sql.internal.DdlTypeImpl;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.FilterType;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.orm.jpa.persistenceunit.PersistenceManagedTypes;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.testcontainers.containers.PostgreSQLContainer;

import com.mdtlabs.coreplatform.spiceservice.common.model.DiseaseCategory;
import com.mdtlabs.coreplatform.spiceservice.common.model.ModelQuestions;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.DiseaseCategoryRepository;
import com.mdtlabs.coreplatform.spiceservice.staticdata.repository.ModelQuestionsRepository;

import jakarta.persistence.Entity;

/**
 * <p>
 * Minimal Spring configuration for integration tests that need real Hibernate lazy-loading behaviour: one PostgreSQL
 * datasource, one persistence unit limited to the {@link DiseaseCategory} and {@link ModelQuestions} object graphs and
 * only the {@link DiseaseCategoryRepository} and {@link ModelQuestionsRepository}. Neither Open Session In View nor a
 * surrounding transaction exists, which is how the service behaves in production with
 * {@code spring.jpa.open-in-view=false}.
 * </p>
 */
@Configuration
@EnableTransactionManagement
@EnableJpaRepositories(basePackageClasses = DiseaseCategoryRepository.class,
        includeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE,
                classes = { DiseaseCategoryRepository.class, ModelQuestionsRepository.class }))
public class DiseaseCategoryJpaTestConfiguration {

    private static final String POSTGRES_IMAGE = "postgres:18-alpine";
    private static final String JSONB = "jsonb";
    private static final String HBM2DDL_AUTO = "hibernate.hbm2ddl.auto";
    private static final String HBM2DDL_CREATE = "create";
    private static final String DIALECT = "hibernate.dialect";

    private static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>(POSTGRES_IMAGE);

    static {
        POSTGRES.start();
    }

    @Bean
    DataSource dataSource() {
        return new DriverManagerDataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
    }

    @Bean
    JdbcTemplate jdbcTemplate(DataSource dataSource) {
        return new JdbcTemplate(dataSource);
    }

    @Bean
    LocalContainerEntityManagerFactoryBean entityManagerFactory(DataSource dataSource) {
        PersistenceManagedTypes managedTypes = PersistenceManagedTypes.of(
                entityClosure(DiseaseCategory.class, ModelQuestions.class).stream().map(Class::getName).toList(),
                List.of());
        LocalContainerEntityManagerFactoryBean factory = new LocalContainerEntityManagerFactoryBean();
        factory.setDataSource(dataSource);
        factory.setManagedTypes(managedTypes);
        factory.setJpaVendorAdapter(new HibernateJpaVendorAdapter());
        Properties properties = new Properties();
        properties.put(HBM2DDL_AUTO, HBM2DDL_CREATE);
        properties.put(DIALECT, JsonbPostgreSqlDialect.class.getName());
        factory.setJpaProperties(properties);
        return factory;
    }

    @Bean
    PlatformTransactionManager transactionManager(LocalContainerEntityManagerFactoryBean factory) {
        return new JpaTransactionManager(factory.getObject());
    }

    /**
     * Collects the entity classes reachable from the given roots through their fields, so that only that object graph
     * is mapped and its schema generated.
     */
    private static Set<Class<?>> entityClosure(Class<?>... roots) {
        Set<Class<?>> entities = new HashSet<>();
        for (Class<?> root : roots) {
            collect(root, entities);
        }
        return entities;
    }

    private static void collect(Class<?> type, Set<Class<?>> entities) {
        if (type.isAnnotationPresent(Entity.class) && !entities.add(type)) {
            return;
        }
        for (Class<?> current = type; current != null && current != Object.class; current = current.getSuperclass()) {
            for (Field field : current.getDeclaredFields()) {
                collectType(field.getGenericType(), entities);
            }
        }
    }

    private static void collectType(Type type, Set<Class<?>> entities) {
        if (type instanceof Class<?> clazz && clazz.isAnnotationPresent(Entity.class)) {
            collect(clazz, entities);
        } else if (type instanceof ParameterizedType parameterized) {
            for (Type argument : parameterized.getActualTypeArguments()) {
                collectType(argument, entities);
            }
        }
    }

    /**
     * The entities map JSON columns with {@code JsonBinaryType}, whose SQL type code Hibernate cannot map to a column
     * type when generating the test schema; production columns are {@code jsonb}.
     */
    public static class JsonbPostgreSqlDialect extends PostgreSQLDialect {

        @Override
        public void contributeTypes(TypeContributions typeContributions, ServiceRegistry serviceRegistry) {
            super.contributeTypes(typeContributions, serviceRegistry);
            typeContributions.getTypeConfiguration().getDdlTypeRegistry()
                    .addDescriptor(new DdlTypeImpl(SqlTypes.OTHER, JSONB, this));
        }
    }
}

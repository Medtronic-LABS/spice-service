package com.mdtlabs.coreplatform.spiceservice.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Properties;

import javax.sql.DataSource;

import org.hibernate.event.service.spi.EventListenerRegistry;
import org.hibernate.event.spi.EventType;
import org.hibernate.internal.SessionFactoryImpl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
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
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.postgresql.PostgreSQLContainer;

import com.mdtlabs.coreplatform.commonservice.common.audit.AuditLogListener;
import com.mdtlabs.coreplatform.commonservice.common.audit.AuditLogWriter;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.AuditLog;
import com.mdtlabs.coreplatform.commonservice.common.repository.AuditLogRepository;
import com.mdtlabs.coreplatform.spiceservice.common.model.Menu;
import com.mdtlabs.coreplatform.spiceservice.common.model.Meta;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.PersistenceContext;

/**
 * UHIS-3203, first task: does a plain JPA update to {@code Menu} and {@code Meta} already produce an {@code audit_log}
 * row through the Hibernate {@link AuditLogListener}, including the jsonb and array columns? Real PostgreSQL through
 * Testcontainers, the real listener and writer; needs a Docker daemon. Run with
 * {@code mvn test -Dtest=MenuMetaAuditIT}.
 */
@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = MenuMetaAuditIT.Config.class)
class MenuMetaAuditIT {

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @PersistenceContext
    private EntityManager entityManager;

    @AfterEach
    void cleanUp() {
        jdbcTemplate.update("delete from audit_log");
        jdbcTemplate.update("delete from menu");
        jdbcTemplate.update("delete from meta");
    }

    private <T> T inTransaction(java.util.function.Supplier<T> work) {
        return new TransactionTemplate(transactionManager).execute(status -> work.get());
    }

    private List<Map<String, Object>> auditRows(String entity) {
        return jdbcTemplate.queryForList(
                "select action, entity_id, changes::text as changes from audit_log where entity = ? order by id", entity);
    }

    @Test
    void menuUpdateIsAuditedIncludingJsonbAndArrayColumns() {
        Long id = inTransaction(() -> {
            Menu menu = new Menu();
            menu.setRoleName("SK");
            menu.setMenus(List.of(Map.of("name", "HOUSEHOLDS", "isActive", true)));
            menu.setMeta(List.of("a"));
            menu.setAppTypes(List.of("COMMUNITY"));
            menu.setJsonDisplayValues(Map.of("en", List.of(Map.of("name", "HOUSEHOLDS", "label", "Households"))));
            entityManager.persist(menu);
            return menu.getId();
        });
        inTransaction(() -> {
            Menu menu = entityManager.find(Menu.class, id);
            menu.setMenus(List.of(Map.of("name", "HOUSEHOLDS", "isActive", false)));
            menu.setMeta(List.of("a", "b"));
            menu.setAppTypes(List.of("COMMUNITY", "NON_COMMUNITY"));
            menu.setJsonDisplayValues(Map.of("en", List.of(Map.of("name", "HOUSEHOLDS", "label", "Homes"))));
            return null;
        });
        List<Map<String, Object>> rows = auditRows("Menu");
        System.out.println("MENU AUDIT ROWS: " + rows);
        assertEquals(List.of("CREATE", "UPDATE"), rows.stream().map(row -> row.get("action")).toList());
        String update = (String) rows.get(1).get("changes");
        for (String column : List.of("menus", "meta", "appTypes", "jsonDisplayValues")) {
            assertTrue(update.contains("\"" + column + "\""), "UPDATE diff is missing " + column + ": " + update);
        }
    }

    @Test
    void metaUpdateIsAudited() {
        Long id = inTransaction(() -> {
            Meta meta = new Meta();
            meta.setName("Cough");
            meta.setAppTypes(List.of("COMMUNITY"));
            entityManager.persist(meta);
            return meta.getId();
        });
        inTransaction(() -> {
            Meta meta = entityManager.find(Meta.class, id);
            meta.setName("Dry cough");
            meta.setActive(false);
            meta.setAppTypes(List.of("COMMUNITY", "NON_COMMUNITY"));
            return null;
        });
        List<Map<String, Object>> rows = auditRows("Meta");
        System.out.println("META AUDIT ROWS: " + rows);
        assertEquals(List.of("CREATE", "UPDATE"), rows.stream().map(row -> row.get("action")).toList());
        String update = (String) rows.get(1).get("changes");
        for (String column : List.of("name", "appTypes")) {
            assertTrue(update.contains("\"" + column + "\""), "UPDATE diff is missing " + column + ": " + update);
        }
    }

    @Configuration
    @EnableTransactionManagement
    @EnableJpaRepositories(basePackageClasses = AuditLogRepository.class,
            includeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = AuditLogRepository.class))
    static class Config {

        private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18-alpine");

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
            LocalContainerEntityManagerFactoryBean factory = new LocalContainerEntityManagerFactoryBean();
            factory.setDataSource(dataSource);
            factory.setManagedTypes(PersistenceManagedTypes.of(
                    List.of(Menu.class.getName(), Meta.class.getName(), AuditLog.class.getName()), List.of()));
            factory.setJpaVendorAdapter(new HibernateJpaVendorAdapter());
            Properties properties = new Properties();
            properties.put("hibernate.hbm2ddl.auto", "create");
            properties.put("hibernate.dialect", DiseaseCategoryJpaTestConfiguration.JsonbPostgreSqlDialect.class.getName());
            factory.setJpaProperties(properties);
            return factory;
        }

        @Bean
        PlatformTransactionManager transactionManager(EntityManagerFactory entityManagerFactory) {
            return new JpaTransactionManager(entityManagerFactory);
        }

        @Bean
        AuditLogWriter auditLogWriter(AuditLogRepository repository, EntityManagerFactory entityManagerFactory) {
            return new AuditLogWriter(repository, entityManagerFactory);
        }

        /** Same registration as {@code HibernateListenerConfig}, minus the legacy writer. */
        @Bean
        AuditLogListener auditLogListener(AuditLogWriter writer, EntityManagerFactory entityManagerFactory) {
            AuditLogListener listener = new AuditLogListener(writer);
            EventListenerRegistry registry = entityManagerFactory.unwrap(SessionFactoryImpl.class)
                    .getServiceRegistry().getService(EventListenerRegistry.class);
            registry.getEventListenerGroup(EventType.POST_INSERT).appendListener(listener);
            registry.getEventListenerGroup(EventType.POST_UPDATE).appendListener(listener);
            registry.getEventListenerGroup(EventType.POST_DELETE).appendListener(listener);
            return listener;
        }
    }
}

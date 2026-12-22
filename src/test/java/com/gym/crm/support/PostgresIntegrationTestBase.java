package com.gym.crm.support;

import com.gym.crm.config.AppConfig;
import com.gym.crm.facade.GymFacade;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.core.env.MapPropertySource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.MountableFile;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.Statement;
import java.util.Map;

public abstract class PostgresIntegrationTestBase {

    protected static final PostgreSQLContainer POSTGRES =
            new PostgreSQLContainer("postgres:17-alpine")
                    .withDatabaseName("gym_crm_test")
                    .withUsername("gym_user")
                    .withPassword("gym_pass")
                    .withCopyFileToContainer(
                            MountableFile.forClasspathResource("db/01-schema.sql"),
                            "/docker-entrypoint-initdb.d/01-schema.sql")
                    .withCopyFileToContainer(
                            MountableFile.forClasspathResource("db/02-data.sql"),
                            "/docker-entrypoint-initdb.d/02-data.sql");

    protected static final AnnotationConfigApplicationContext CONTEXT;
    protected static final GymFacade FACADE;
    protected static final DataSource DATA_SOURCE;
    protected static final TransactionTemplate TX_TEMPLATE;

    static {
        POSTGRES.start();

        AnnotationConfigApplicationContext ctx = new AnnotationConfigApplicationContext();
        ctx.getEnvironment().getPropertySources().addFirst(new MapPropertySource(
                "testcontainers",
                Map.of(
                        "db.url", POSTGRES.getJdbcUrl(),
                        "db.username", POSTGRES.getUsername(),
                        "db.password", POSTGRES.getPassword()
                )
        ));
        ctx.register(AppConfig.class);
        ctx.refresh();

        CONTEXT = ctx;
        FACADE = ctx.getBean(GymFacade.class);
        DATA_SOURCE = ctx.getBean(DataSource.class);
        TX_TEMPLATE = new TransactionTemplate(ctx.getBean(PlatformTransactionManager.class));

        Runtime.getRuntime().addShutdownHook(new Thread(CONTEXT::close));
    }

    @BeforeEach
    @AfterEach
    void cleanMutableTables() throws Exception {
        try (Connection connection = DATA_SOURCE.getConnection();
             Statement statement = connection.createStatement()) {
            statement.execute(
                    "TRUNCATE TABLE trainings, trainee2trainer, trainees, trainers, users RESTART IDENTITY CASCADE");
        }
    }
}
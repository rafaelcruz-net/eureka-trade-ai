package com.memetrade.testsupport;

import com.memetrade.pnl.application.StatementLog;
import javax.sql.DataSource;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

/**
 * 261216-web-canvas-fidelity U2, Step 9 (NFR8.4, NFR8.5; tech-stack-decisions.md "Contagem de consultas"): the
 * application {@code dataSource} of the test context wrapped by a {@link java.lang.reflect.Proxy} that records every
 * prepared statement ({@link StatementLog}), so a test counts the statements a route runs instead of trusting the code.
 * Test code only; no new library. A test class that imports it gets a Spring context of its own.
 */
@TestConfiguration(proxyBeanMethods = false)
public class CountingDataSourceConfig {

    /** The statements of the application data source of the context that imports this configuration. */
    public static final StatementLog LOG = new StatementLog();

    @Bean
    static BeanPostProcessor countingDataSource() {
        return new BeanPostProcessor() {
            @Override
            public Object postProcessAfterInitialization(Object bean, String name) {
                return "dataSource".equals(name) && bean instanceof DataSource real ? LOG.wrap(real) : bean;
            }
        };
    }
}

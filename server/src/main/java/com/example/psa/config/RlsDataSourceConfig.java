package com.example.psa.config;

import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.sql.DataSource;

/** Wraps the app's DataSource in RlsDataSource (Flyway's own owner connection is left alone). */
@Configuration
public class RlsDataSourceConfig {

    @Bean
    static BeanPostProcessor rlsDataSourceWrapper() {
        return new BeanPostProcessor() {
            @Override
            public Object postProcessAfterInitialization(Object bean, String beanName) {
                if (bean instanceof DataSource ds && "dataSource".equals(beanName) && !(bean instanceof RlsDataSource)) {
                    return new RlsDataSource(ds);
                }
                return bean;
            }
        };
    }
}

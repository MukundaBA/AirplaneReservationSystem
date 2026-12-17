package com.airline.config;

import javax.sql.DataSource;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.boot.jdbc.DataSourceBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

@Configuration
public class SqlWorkspaceConfig {
    @Bean("sqlWorkspaceJdbcTemplate")
    JdbcTemplate sqlWorkspaceJdbcTemplate(
            @Qualifier("sqlWorkspaceDataSource") ObjectProvider<DataSource> readOnlyDataSource,
            @Qualifier("dataSource") DataSource applicationDataSource) {
        return new JdbcTemplate(readOnlyDataSource.getIfAvailable(() -> applicationDataSource));
    }

    /** Configure SQL_WORKSPACE_DB_USERNAME/PASSWORD with a database user granted SELECT only. */
    @Bean("sqlWorkspaceDataSource")
    @ConditionalOnExpression("'${SQL_WORKSPACE_DB_USERNAME:}' != ''")
    DataSource sqlWorkspaceDataSource(
            @Value("${SQL_WORKSPACE_DB_URL:${spring.datasource.url}}") String url,
            @Value("${SQL_WORKSPACE_DB_USERNAME}") String username,
            @Value("${SQL_WORKSPACE_DB_PASSWORD:}") String password,
            @Value("${spring.datasource.driver-class-name:com.mysql.cj.jdbc.Driver}") String driver) {
        return DataSourceBuilder.create()
                .driverClassName(driver)
                .url(url)
                .username(username)
                .password(password)
                .build();
    }
}

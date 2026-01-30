package com.oa.viz.config;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;

/**
 * JdbcTemplate 配置（多数据源）
 *
 * @author OA Team
 * @since 2024-01-28
 */
@Configuration
public class JdbcTemplateConfig {

    @Primary
    @Bean(name = "primaryJdbcTemplate")
    public JdbcTemplate primaryJdbcTemplate(@Qualifier("primaryDataSource") DataSource dataSource) {
        return new JdbcTemplate(dataSource);
    }

    @Bean(name = "oaJdbcTemplate")
    public JdbcTemplate oaJdbcTemplate(@Qualifier("oaDataSource") DataSource dataSource) {
        return new JdbcTemplate(dataSource);
    }
}

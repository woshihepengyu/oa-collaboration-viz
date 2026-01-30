package com.oa.viz.config;

import com.alibaba.druid.pool.DruidDataSource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import javax.sql.DataSource;

/**
 * 多数据源配置
 *
 * @author OA Team
 * @since 2024-01-28
 */
@Configuration
public class DataSourceConfig {

    @Value("${spring.datasource.primary.url}")
    private String primaryUrl;
    @Value("${spring.datasource.primary.username}")
    private String primaryUsername;
    @Value("${spring.datasource.primary.password}")
    private String primaryPassword;
    @Value("${spring.datasource.primary.driver-class-name}")
    private String primaryDriver;

    @Value("${spring.datasource.oa.url}")
    private String oaUrl;
    @Value("${spring.datasource.oa.username}")
    private String oaUsername;
    @Value("${spring.datasource.oa.password}")
    private String oaPassword;
    @Value("${spring.datasource.oa.driver-class-name}")
    private String oaDriver;

    /**
     * 主数据源（本地数据库）
     */
    @Primary
    @Bean(name = "primaryDataSource")
    @ConfigurationProperties(prefix = "spring.datasource.primary.druid")
    public DataSource primaryDataSource() {
        DruidDataSource dataSource = new DruidDataSource();
        dataSource.setUrl(primaryUrl);
        dataSource.setUsername(primaryUsername);
        dataSource.setPassword(primaryPassword);
        dataSource.setDriverClassName(primaryDriver);
        return dataSource;
    }

    /**
     * OA数据源（泛微OA数据库）
     */
    @Bean(name = "oaDataSource")
    @ConfigurationProperties(prefix = "spring.datasource.oa.druid")
    public DataSource oaDataSource() {
        DruidDataSource dataSource = new DruidDataSource();
        dataSource.setUrl(oaUrl);
        dataSource.setUsername(oaUsername);
        dataSource.setPassword(oaPassword);
        dataSource.setDriverClassName(oaDriver);
        return dataSource;
    }
}

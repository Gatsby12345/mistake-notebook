package com.mistakenote.config;

import org.apache.ibatis.session.SqlSessionFactory;
import org.mybatis.spring.SqlSessionFactoryBean;
import org.mybatis.spring.SqlSessionTemplate;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

import javax.sql.DataSource;

/**
 * MyBatis 配置类
 * <p>
 * 配置 MyBatis 与 Spring Boot 的集成，包括：
 * - SqlSessionFactory 配置
 * - Mapper XML 文件位置映射
 * - 类型别名包扫描
 * - 下划线转驼峰命名配置
 *
 * @author mistake-note
 * @version 1.0.0
 */
@Configuration
@MapperScan("com.mistakenote.mapper")
public class MybatisConfig {

    /**
     * 创建 SqlSessionFactory Bean
     * <p>
     * 配置 MyBatis 的核心工厂，用于创建 SqlSession
     *
     * @param dataSource 数据源
     * @return SqlSessionFactory 实例
     * @throws Exception 配置异常
     */
    @Bean
    public SqlSessionFactory sqlSessionFactory(DataSource dataSource) throws Exception {
        SqlSessionFactoryBean factoryBean = new SqlSessionFactoryBean();
        factoryBean.setDataSource(dataSource);

        // 设置 XML 映射文件位置
        Resource[] resources = new PathMatchingResourcePatternResolver()
                .getResources("classpath:mapper/*.xml");
        factoryBean.setMapperLocations(resources);

        // 设置 MyBatis 全局配置
        org.apache.ibatis.session.Configuration configuration =
                new org.apache.ibatis.session.Configuration();
        // 开启驼峰命名自动映射（下划线 -> 驼峰）
        configuration.setMapUnderscoreToCamelCase(true);
        // 使用标准输出日志
        configuration.setLogImpl(org.apache.ibatis.logging.stdout.StdOutImpl.class);
        factoryBean.setConfiguration(configuration);

        return factoryBean.getObject();
    }

    /**
     * 创建 SqlSessionTemplate Bean
     * <p>
     * SqlSessionTemplate 是 MyBatis-Spring 的核心类，
     * 负责管理 SqlSession 的生命周期和事务
     *
     * @param sqlSessionFactory SqlSessionFactory 实例
     * @return SqlSessionTemplate 实例
     */
    @Bean
    public SqlSessionTemplate sqlSessionTemplate(SqlSessionFactory sqlSessionFactory) {
        return new SqlSessionTemplate(sqlSessionFactory);
    }
}

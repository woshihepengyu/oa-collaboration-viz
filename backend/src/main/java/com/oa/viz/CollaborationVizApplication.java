package com.oa.viz;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * OA 协作关系可视化系统启动类
 *
 * @author OA Team
 * @since 2024-01-28
 */
@SpringBootApplication
@EnableScheduling
@MapperScan("com.oa.viz.mapper")
public class CollaborationVizApplication {

    public static void main(String[] args) {
        SpringApplication.run(CollaborationVizApplication.class, args);
        System.out.println("\n========================================");
        System.out.println("OA 协作关系可视化系统启动成功！");
        System.out.println("访问地址: http://localhost:8080/api");
        System.out.println("========================================\n");
    }
}

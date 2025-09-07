//package gu.project.navigator;
//
//import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
//import org.springframework.context.annotation.Bean;
//import org.springframework.context.annotation.Configuration;
//import org.testcontainers.containers.MySQLContainer;
//
///**
// * 仅当 testcontainers.enabled=true 时才初始化容器，
// * 默认不创建 Bean，避免因缺少 Docker 而启动失败。
// */
//@Configuration
//@ConditionalOnProperty(name = "spring.testcontainers.enabled",
//        havingValue = "true",
//        matchIfMissing = true)
//public class TestcontainersConfiguration {
//
//    @Bean(destroyMethod = "stop")
//    public MySQLContainer<?> mysqlContainer() {
//        MySQLContainer<?> container = new MySQLContainer<>("mysql:8.0")
//                .withDatabaseName("navigator")
//                .withUsername("root")
//                .withPassword("your_password");
//        container.start();
//        return container;
//    }
//}

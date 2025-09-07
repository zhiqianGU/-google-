package gu.project.navigator;

import org.springframework.boot.SpringApplication;

public class TestDaohangApplication {

    public static void main(String[] args) {
        SpringApplication.from(NavigatorApplication::main).with(TestcontainersConfiguration.class).run(args);
    }

}

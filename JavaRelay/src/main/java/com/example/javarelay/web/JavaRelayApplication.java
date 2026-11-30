package com.example.javarelay.web;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication(scanBasePackages = "com.example.javarelay")
@EnableScheduling
@EnableAsync
@MapperScan({
        "com.example.javarelay.data.mapper",
        "com.example.javarelay.orderstatus.mapper",
        "com.example.javarelay.orderstatus.node",
        "com.example.javarelay.datamanage.route.mapper",
        "com.example.javarelay.datamanage.mapper",
        "com.example.javarelay.orderstatus.dispatch.record.mapper"
})
public class JavaRelayApplication {

    public static void main(String[] args) {
        SpringApplication.run(JavaRelayApplication.class, args);
    }

}

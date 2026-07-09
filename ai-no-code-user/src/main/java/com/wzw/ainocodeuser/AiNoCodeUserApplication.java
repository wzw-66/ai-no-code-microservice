package com.wzw.ainocodeuser;

import org.apache.dubbo.config.spring.context.annotation.EnableDubbo;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;

@SpringBootApplication
@EnableDubbo
@MapperScan("com.wzw.ainocodeuser.mapper")
@ComponentScan("com.wzw")
public class AiNoCodeUserApplication {
    public static void main(String[] args) {
        SpringApplication.run(AiNoCodeUserApplication.class, args);
    }
}

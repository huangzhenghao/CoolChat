package com.coolchat;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.coolchat.mapper")
public class CoolChatApplication {

    public static void main(String[] args) {
        SpringApplication.run(CoolChatApplication.class, args);
    }
}

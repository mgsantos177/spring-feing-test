package com.chatbank;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@EnableFeignClients
public class DocChatbankApplication {

    public static void main(String[] args) {
        SpringApplication.run(DocChatbankApplication.class, args);
    }

}


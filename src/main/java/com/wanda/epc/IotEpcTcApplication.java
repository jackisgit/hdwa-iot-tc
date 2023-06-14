package com.wanda.epc;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan(basePackages = "com.wanda.epc.mapper")
public class IotEpcTcApplication {

    public static void main(String[] args) {
        SpringApplication.run(IotEpcTcApplication.class, args);
    }

}
package com.wanda.epc;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class IotEpaTCApplication {

    public static void main(String[] args)  {
        SpringApplication.run(IotEpaTCApplication.class, args);
    }

}

package com.wanda.epc.device;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

/**
 * @program: iot_epc
 * @description: 停车采集
 * @author: liurs
 * @create: 2024-01-24 08:59
 **/
@Configuration
@EnableScheduling
public class CommonTask {

    @Autowired
    private DeviceHandler deviceHandler;

    @Scheduled(cron = "0/60 * * * * ?")
    public boolean processData() {
        return deviceHandler.processData();
    }


    @Scheduled(cron = "40 10 * * * ?")
    public void getToken() throws Exception {
        deviceHandler.init();
    }

}

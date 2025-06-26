package com.wanda.epc.device;

import com.alibaba.fastjson.JSONObject;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * @author abao
 * @since 2025/6/25
 */
@RestController
@RequestMapping("/park")
@Slf4j
public class OnlineDataController {

    @Autowired
    private ParkDevice parkDevice;

    @PostMapping("/deviceData")
    public void getData(@RequestBody JSONObject jsonObject) {
        parkDevice.getOnlineStatus(jsonObject);
    }
}

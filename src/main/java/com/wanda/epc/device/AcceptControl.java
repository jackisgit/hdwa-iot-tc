package com.wanda.epc.device;

import com.alibaba.fastjson.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * @author abao
 */
@RequestMapping("/accept")
@RestController
public class AcceptControl {

    @Autowired
    private Device device;


    @PostMapping("/parkingData")
    public Object parkingData(@RequestBody List<JSONObject> list) {
        if (list == null || list.size() == 0) {
            return "数据为空";
        }
        device.parkingData(list);
        return "success";
    }


}


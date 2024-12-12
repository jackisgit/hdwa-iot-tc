package com.wanda.epc.device;

import cn.hutool.core.exceptions.ExceptionUtil;
import com.alibaba.fastjson.JSONArray;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * @author abao
 */
@RequestMapping("/accept")
@RestController
public class AcceptControl {

    @Autowired
    private Device device;


    @PostMapping("/onlineData")
    public Object onlineData(@RequestBody JSONArray jsonArray) {
        if (jsonArray==null || jsonArray.size() == 0) {
            return "";
        }
        device.online(jsonArray);
        return null;
    }


}


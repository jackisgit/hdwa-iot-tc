package com.wanda.epc.device;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.wanda.epc.param.DeviceMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * @author liurs
 * @description 车安停车子系统对接
 * @date 2024/01/24
 */
@Slf4j
@Service
public class Device extends BaseDevice {


    @Override
    public void sendMessage(DeviceMessage dm) {
        if (dm != null) {
            commonDevice.sendMessage(dm);
        }
    }

    public void online(JSONArray jsonArray){

    }

    @Override
    public boolean processData() {
        List<JSONObject> parkStateList = new ArrayList<>();
        if (!CollectionUtils.isEmpty(parkStateList)) {
            parkStateList.forEach(parkState -> {
                String no = parkState.getString("no");
                //-1:未知，0:空位，1:占位，2:异常
                String status = parkState.getString("status");
                List<DeviceMessage> failStatusList = deviceParamListMap.get(no + "_failurestatus");
                if (!CollectionUtils.isEmpty(failStatusList)) {
                    for (DeviceMessage failStatus : failStatusList) {
                        if ("2".equals(status)) {
                            failStatus.setValue("1");
                        } else {
                            failStatus.setValue("0");
                        }
                        sendMessage(failStatus);
                        log.info("停车采集发送在故障状态数据：{}", JSON.toJSONString(failStatus));
                    }
                }
                List<DeviceMessage> onlineStatusList = deviceParamListMap.get(no + "_onlinestatus");
                if (!CollectionUtils.isEmpty(onlineStatusList)) {
                    for (DeviceMessage onlineStatus : onlineStatusList) {
                        if ("2".equals(status)) {
                            onlineStatus.setValue("0");
                        } else {
                            onlineStatus.setValue("1");
                        }
                        sendMessage(onlineStatus);
                        log.info("停车采集发送在线状态数据：{}", JSON.toJSONString(onlineStatus));
                    }
                }
                List<DeviceMessage> occupyStatusList = deviceParamListMap.get(no + "_occupystatus");
                if (!CollectionUtils.isEmpty(occupyStatusList)) {
                    for (DeviceMessage occupyStatus : occupyStatusList) {
                        if ("1".equals(status)) {
                            occupyStatus.setValue("1");
                        } else {
                            occupyStatus.setValue("0");
                        }
                        sendMessage(occupyStatus);
                        log.info("停车采集发送占用状态数据：{}", JSON.toJSONString(occupyStatus));
                    }
                }

            });
        }
        return true;
    }

    @Override
    public void dispatchCommand(String meter, Integer funcid, String value, String message) throws Exception {

    }

    @Override
    public boolean processData(String... obj) throws Exception {
        return false;
    }


    public int randomMath() {
        // 创建一个Random对象
        Random random = new Random();
        // 生成0到99之间的随机数
        return random.nextInt(100);
    }
}

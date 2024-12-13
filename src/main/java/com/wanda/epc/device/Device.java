package com.wanda.epc.device;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.wanda.epc.param.DeviceMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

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

    public void parkingData(List<JSONObject> list) {
        log.info("接收到车位状态数据：{}", JSON.toJSONString(list));
        list.forEach(parkState -> {
            String no = parkState.getString("CAM_LOCATION");
            String status = parkState.getString("PlaceStatus");
            //是否占用
            List<DeviceMessage> isOccupyStatusList = deviceParamListMap.get(no + "_isOccupy");
            if (!CollectionUtils.isEmpty(isOccupyStatusList)) {
                for (DeviceMessage data : isOccupyStatusList) {
                    if ("1".equals(status)) {
                        data.setValue("1");
                    } else {
                        data.setValue("0");
                    }
                    sendMessage(data);
                    log.info("发送状态数据：{}", JSON.toJSONString(data));
                }
            }
            //在离线
            List<DeviceMessage> onlineStatusList = deviceParamListMap.get(no + "_onlineStatus");
            if (!CollectionUtils.isEmpty(onlineStatusList)) {
                for (DeviceMessage onlineStatus : onlineStatusList) {
                    if (status == null) {
                        onlineStatus.setValue("0");
                    } else {
                        onlineStatus.setValue("1");
                    }
                    sendMessage(onlineStatus);
                    log.info("发送在离线数据：{}", JSON.toJSONString(onlineStatus));
                }
            }
            //故障
            List<DeviceMessage> failStatusList = deviceParamListMap.get(no + "_faultStatus");
            if (!CollectionUtils.isEmpty(failStatusList)) {
                for (DeviceMessage failStatus : failStatusList) {
                    if (status == null) {
                        failStatus.setValue("1");
                    } else {
                        failStatus.setValue("0");
                    }
                    sendMessage(failStatus);
                    log.info("发送故障状态数据：{}", JSON.toJSONString(failStatus));
                }
            }
        });
    }

    @Override
    public boolean processData() {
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

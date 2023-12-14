package com.wanda.epc.device;

import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.JSONPath;
import com.wanda.epc.param.DeviceMessage;
import com.wanda.epc.util.HttpClientUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.util.List;

/**
 * <p>
 * 德立云停车采集
 * </p>
 *
 * @author liurs
 * @since 2023/12/14
 */
@Slf4j
@Service
public class ParkDevice extends BaseDevice {

    @Autowired
    private CommonDevice commonDevice;

    @Value("${park.url}")
    private String url;

    @Value("${park.lotStateUrl}")
    private String lotStateUrl;

    @Value("${park.deviceStateUrl}")
    private String deviceStateUrl;

    @Override
    public void sendMessage(DeviceMessage dm) {
        if (dm != null) {
            commonDevice.sendMessage(dm);
        }
    }

    @Override
    public boolean processData() {
        log.info("=====================开始进行停车采集=====================");
        try {
            List<JSONObject> lotStateList = queryLotState();
            for (JSONObject lotState :lotStateList){
                String name = lotState.getString("name");
                String state = lotState.getString("state");
                List<DeviceMessage> stateMessagesList = deviceParamListMap.get(name+"_state");
                if (!CollectionUtils.isEmpty(stateMessagesList)){
                    for (DeviceMessage deviceMessage : stateMessagesList){
                        deviceMessage.setValue(state);
                        sendMessage(deviceMessage);
                        log.info("车位名称:{}  的状态值: {}", name, state);
                    }
                }
                String alarm = lotState.getString("alarm");
                List<DeviceMessage> alarmMessagesList = deviceParamListMap.get(name+"_alarm");
                if (!CollectionUtils.isEmpty(alarmMessagesList)){
                    for (DeviceMessage deviceMessage : alarmMessagesList){
                        deviceMessage.setValue(alarm);
                        sendMessage(deviceMessage);
                        log.info("{}设备 车位名称:{} 值:{} ", deviceMessage.getEqId(), name, state);
                    }
                }
            }
            List<JSONObject> deviceStateList = queryDeviceState();
            for (JSONObject deviceState :deviceStateList) {
                String ip = deviceState.getString("ip");
                String state = deviceState.getString("state");
                List<DeviceMessage> stateMessagesList = deviceParamListMap.get(ip + "_state");
                if (!CollectionUtils.isEmpty(stateMessagesList)) {
                    for (DeviceMessage deviceMessage : stateMessagesList) {
                        deviceMessage.setValue(state);
                        sendMessage(deviceMessage);
                        log.info("探测器:{}  的状态值: {}", ip, state);
                    }
                }
            }
        } catch (Exception e) {
            log.error("车位状态采集失败, " + e.getMessage(), e);
        }
        log.info("=====================停车采集完成=====================");
        return true;
    }


    /***
     * 获取车位状态
     * state车位状态（0：无车、1：有车）
     */
    public List<JSONObject> queryLotState() {
        String result = HttpClientUtil.getHttp(url + lotStateUrl,null);
        List<JSONObject> lotStateList = (List) JSONPath.eval(result, "$.list");
        return lotStateList;
    }

    /***
     * 获取设备状态
     * state设备状态（0：离线、1：在线）
     */
    public List<JSONObject> queryDeviceState() {
        String result = HttpClientUtil.getHttp(url + deviceStateUrl,null);
        List<JSONObject> deviceStateList = (List) JSONPath.eval(result, "$.nodeStateList");
        return deviceStateList;
    }

    @Override
    public void dispatchCommand(String meter, Integer funcid, String value, String message) {
    }

    @Override
    public boolean processData(String... obj) {
        return false;
    }

}
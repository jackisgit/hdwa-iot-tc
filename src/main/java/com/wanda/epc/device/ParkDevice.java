package com.wanda.epc.device;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.JSONPath;
import com.wanda.epc.param.DeviceMessage;
import com.wanda.epc.util.HttpClientUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * <p>
 * http科托停车采集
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

    @Value("${park.getFloorUrl}")
    private String floorUrl;

    @Value("${park.getFloorParkUrl}")
    private String floorParkUrl;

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
            List<JSONObject> floorList = queryFloor();
            floorList.forEach(floor->{
                String floorId = floor.getString("MapID");
                List<JSONObject> objectList = queryParkStatus(floorId);
                objectList.forEach(object->{
                    //0无车 1有车 2故障
                    String busnumber = object.getString("Busnumber");
                    String state = object.getString("State");
                    List<DeviceMessage> failStatusList = deviceParamListMap.get(busnumber+"_failurestatus");
                    if (!CollectionUtils.isEmpty(failStatusList)) {
                        for (DeviceMessage failStatus : failStatusList) {
                            if (state.equals("2")) {
                                failStatus.setValue("1");
                            } else {
                                failStatus.setValue("0");
                            }
                            sendMessage(failStatus);
                            log.info("停车采集发送在故障状态数据：{}", JSON.toJSONString(failStatus));
                        }
                    }
                    List<DeviceMessage> onlineStatusList = deviceParamListMap.get(busnumber+"_onlinestatus");
                    if (!CollectionUtils.isEmpty(onlineStatusList)) {
                        for (DeviceMessage onlineStatus : onlineStatusList) {
                            if (state.equals("2")) {
                                onlineStatus.setValue("0");
                            } else {
                                onlineStatus.setValue("1");
                            }
                            sendMessage(onlineStatus);
                            log.info("停车采集发送在线状态数据：{}", JSON.toJSONString(onlineStatus));
                        }
                    }
                    List<DeviceMessage> occupyStatusList = deviceParamListMap.get(busnumber+"_occupystatus");
                    if (!CollectionUtils.isEmpty(occupyStatusList)) {
                        for (DeviceMessage occupyStatus : occupyStatusList) {
                            if (state.equals("1")) {
                                occupyStatus.setValue("1");
                            } else {
                                occupyStatus.setValue("0");
                            }
                            sendMessage(occupyStatus);
                            log.info("停车采集发送占用状态数据：{}", JSON.toJSONString(occupyStatus));
                        }
                    }
                });
            });
        } catch (Exception e) {
            log.error("车位状态采集失败, " + e.getMessage(), e);
        }
        log.info("=====================停车采集完成=====================");
        return true;
    }

    private List<JSONObject> queryFloor() {
        Map<String, String> params = new HashMap<>();
        String tempTime = getTempTime();
        params.put("dbtype", "3");
        params.put("temp", tempTime);
        String result = HttpClientUtil.getHttp(url + floorUrl, params);
        List<JSONObject> floorList = JSON.parseArray(result, JSONObject.class);
        return floorList;
    }

    private List<JSONObject> queryParkStatus(String floorId) {
        Map<String, String> params = new HashMap<>();
        String tempTime = getTempTime();
        params.put("dbtype", "3");
        params.put("mapid", floorId);
        params.put("temp", tempTime);
        String result = HttpClientUtil.getHttp(url + floorParkUrl, params);
        List<JSONObject> floorParkList =  JSON.parseArray(result, JSONObject.class);
        return floorParkList;
    }

    private String getTempTime(){
        LocalDateTime now = LocalDateTime.now().minus(3, ChronoUnit.MINUTES);
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
        return now.format(formatter);
    }

    @Override
    public void dispatchCommand(String meter, Integer funcid, String value, String message) {
    }

    @Override
    public boolean processData(String... obj) {
        return false;
    }

}
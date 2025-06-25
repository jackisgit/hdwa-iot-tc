package com.wanda.epc.device;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.wanda.epc.param.DeviceMessage;
import com.wanda.epc.util.OkHttpClientUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

/**
 * <p>
 * http科拓停车采集
 * </p>
 *
 * @since 2024/6/13
 */
@Slf4j
@Service
public class ParkDevice extends BaseDevice {

    @Autowired
    private CommonDevice commonDevice;

    @Value("${park.url}")
    private String url;

    @Value("${park.appCode}")
    private String appCode;

    @Value("${park.secret}")
    private String secret;

    @Value("${park.getSign}")
    private String getSign;

    @Value("${park.getDeviceInfoPageStatus}")
    private String getDeviceInfoPageStatus;


    @Override
    public void sendMessage(DeviceMessage dm) {
        if (dm != null) {
            commonDevice.sendMessage(dm);
        }
    }


    public void getOnlineStatus(JSONObject jsonObject) {
        log.warn("停车采集数据-在线状态：{}", jsonObject);
        String deviceType = jsonObject.getString("type");
        if (!deviceType.equals("detector")) {
            return;
        }
        JSONArray list = jsonObject.getJSONArray("data");
        list.forEach(object -> {
            LinkedHashMap<String, Object> data = (LinkedHashMap<String, Object>) object;
            String status = data.get("deviceStatus").toString();
            List<LinkedHashMap<String, String>> idParkingNumbers = (List<LinkedHashMap<String, String>>) data.get("idParkingNumbers");

            idParkingNumbers.forEach(parkNumber -> {
                String spaceNo = parkNumber.get("parkingSpaceNumber");
                //在线状态 0离线 1在线
                List<DeviceMessage> occupyStatusList = deviceParamListMap.get(spaceNo + "_onlineStatus");
                if (!CollectionUtils.isEmpty(occupyStatusList)) {
                    for (DeviceMessage occupyStatus : occupyStatusList) {
                        occupyStatus.setValue(status);
                        sendMessage(occupyStatus);
                        log.info("停车采集发送在离线状态数据：{}", JSON.toJSONString(occupyStatus));
                    }
                }
            });
        });
    }

    @Override
    public boolean processData() {
        log.info("=====================开始进行停车采集=====================");
        try {
            //是否占用和故障
            getSpaceStatus().forEach(object -> {
                JSONObject data = (JSONObject) object;
                log.debug("停车采集数据-占用和故障：{}", data);

                String spaceNo = data.getString("parkingSpaceNumber2");
                String status = data.getString("parkingSpaceStatus");

                List<DeviceMessage> failStatusList = deviceParamListMap.get(spaceNo + "_faultStatus");
                if (!CollectionUtils.isEmpty(failStatusList)) {
                    for (DeviceMessage failStatus : failStatusList) {
                        if (StringUtils.isEmpty(status)) {
                            failStatus.setValue("1");
                        } else {
                            failStatus.setValue("0");
                        }
                        sendMessage(failStatus);
                        log.info("停车采集发送在故障状态数据：{}", JSON.toJSONString(failStatus));
                    }
                }
                //是否占用点位 0无车 1有车
                List<DeviceMessage> occupyStatusList = deviceParamListMap.get(spaceNo + "_isOccupy");
                if (!CollectionUtils.isEmpty(occupyStatusList)) {
                    for (DeviceMessage occupyStatus : occupyStatusList) {
                        occupyStatus.setValue(status);
                        sendMessage(occupyStatus);
                        log.info("停车采集发送占用状态数据：{}", JSON.toJSONString(occupyStatus));
                    }
                }
            });
        } catch (Exception e) {
            log.error("车位状态采集失败, " + e.getMessage(), e);
        }
        log.info("=====================停车采集完成=====================");
        return true;
    }

    /**
     * 获取sign
     *
     * @return
     * @throws Exception
     */
    private String getSign() throws Exception {
        LocalDateTime currentDateTime = LocalDateTime.now();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
        String time = currentDateTime.format(formatter);
        String params = "?key=" + appCode + "&timestamp=" + time + "&version=V3.0.0&secret=" + secret;
        String urlString = url + getSign + params;
        log.warn("获取sign接口参数:{}", urlString);
        JSONObject jsonObject = OkHttpClientUtil.httpGet(urlString);
        log.warn("获取sign接口返回:{}", jsonObject);
        return jsonObject.getString("data");
    }

    /**
     * 车位状态查询接口
     *
     * @return
     */
    private JSONArray getSpaceStatus() throws Exception {
        String sign = getSign();
        LocalDateTime currentDateTime = LocalDateTime.now();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
        String time = currentDateTime.format(formatter);
        String paramsUrl = "?key=" + appCode + "&timestamp=" + time + "&version=V3.0.0&sign=" + sign;
        String urlString = url + getDeviceInfoPageStatus + paramsUrl;
        log.warn("车位状态查询接口参数:{}", urlString);
        JSONObject params = new JSONObject();
        params.put("recordStart", 1);
        params.put("pageSize", 5000);
        JSONObject jsonObject = OkHttpClientUtil.httpPost(params, urlString);
        log.warn("车位状态查询接口返回:{}", jsonObject);
        return jsonObject.getJSONObject("data").getJSONArray("list");
    }


    @Override
    public void dispatchCommand(String meter, Integer funcid, String value, String message) {
    }

    @Override
    public boolean processData(String... obj) {
        return false;
    }

}

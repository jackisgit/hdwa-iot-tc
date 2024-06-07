package com.wanda.epc.device;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.wanda.epc.param.DeviceMessage;
import com.wanda.epc.util.HttpClientUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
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

    @Value("${park.appCode}")
    private String appCode;

    @Value("${park.secret}")
    private String secret;

    @Value("${park.getSpaceStatus}")
    private String getSpaceStatus;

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
            getSpaceStatus().forEach(object -> {
                JSONObject data = (JSONObject) object;
                log.warn("停车采集数据：{}", data);

                //0无车 1有车 2故障
                //String busnumber = data.getString("Busnumber");
                //String state = data.getString("State");
                //List<DeviceMessage> failStatusList = deviceParamListMap.get(busnumber + "_failurestatus");
                //if (!CollectionUtils.isEmpty(failStatusList)) {
                //    for (DeviceMessage failStatus : failStatusList) {
                //        if (state.equals("2")) {
                //            failStatus.setValue("1");
                //        } else {
                //            failStatus.setValue("0");
                //        }
                //        sendMessage(failStatus);
                //        log.info("停车采集发送在故障状态数据：{}", JSON.toJSONString(failStatus));
                //    }
                //}
                //List<DeviceMessage> onlineStatusList = deviceParamListMap.get(busnumber + "_onlinestatus");
                //if (!CollectionUtils.isEmpty(onlineStatusList)) {
                //    for (DeviceMessage onlineStatus : onlineStatusList) {
                //        if (state.equals("2")) {
                //            onlineStatus.setValue("0");
                //        } else {
                //            onlineStatus.setValue("1");
                //        }
                //        sendMessage(onlineStatus);
                //        log.info("停车采集发送在线状态数据：{}", JSON.toJSONString(onlineStatus));
                //    }
                //}
                //List<DeviceMessage> occupyStatusList = deviceParamListMap.get(busnumber + "_occupystatus");
                //if (!CollectionUtils.isEmpty(occupyStatusList)) {
                //    for (DeviceMessage occupyStatus : occupyStatusList) {
                //        if (state.equals("1")) {
                //            occupyStatus.setValue("1");
                //        } else {
                //            occupyStatus.setValue("0");
                //        }
                //        sendMessage(occupyStatus);
                //        log.info("停车采集发送占用状态数据：{}", JSON.toJSONString(occupyStatus));
                //    }
                //}
            });
        } catch (Exception e) {
            log.error("车位状态采集失败, " + e.getMessage(), e);
        }
        log.info("=====================停车采集完成=====================");
        return true;
    }

    /**
     * 车位状态查询接口
     *
     * @return
     */
    private JSONArray getSpaceStatus() {
        Map<String, Object> params = new HashMap<>(16);
        Map<String, Object> data = new HashMap<>(16);
        long timeMillis = System.currentTimeMillis();
        String cmd = "getSpaceStatus";
        data.put("areaId", -1);
        data.put("floorId", -1);

        params.put("data", data);
        params.put("cmd", cmd);
        params.put("ts", timeMillis);
        log.warn("加密前：" + cmd + "+" + timeMillis + "+" + appCode + "+" + secret);
        params.put("sign", encrypt(cmd + timeMillis + appCode + secret));

        String result = HttpClientUtil.postHttp(url + getSpaceStatus, params);
        return ((JSONObject) JSONObject.parse(result)).getJSONArray("content");
    }

    private String getTempTime() {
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


    /**
     * 加密
     *
     * @param input
     * @return
     */
    public String encrypt(String input) {
        try {
            // 创建MD5 MessageDigest实例
            MessageDigest md = MessageDigest.getInstance("MD5");
            // 更新输入字符串的字节
            byte[] bytes = md.digest(input.getBytes());
            // 将字节数组转换为16进制字符串
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) {
                sb.append(String.format("%02x", 0xFF & b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("MD5 not supported", e);
        }
    }

}

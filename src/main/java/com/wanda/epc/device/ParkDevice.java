package com.wanda.epc.device;

import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.alibaba.fastjson.JSON;
import com.wanda.epc.param.DeviceMessage;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * <p>
 * 停车采集
 * </p>
 *
 * @author chenxin
 * @since 2023/9/7
 */
@Slf4j
@Service
public class ParkDevice extends BaseDevice {

    @Autowired
    private CommonDevice commonDevice;

    @Value("${epc.gcId}")
    private String gcId;

    @Value("${epc.gatewayId}")
    private String gatewayId;

    @Value("${park.ip}")
    private String ip;

    /**
     * 获取车场树状表格
     */
    private static String parkURL = "/api/Park/GetParkTreeTable";

    /**
     * 获取车位分页数据
     */
    private static String spaceURL = "/api/Park/GetPlaceParkingLotList";

    @Override
    public void sendMessage(DeviceMessage dm) {
        if (dm != null) {
            commonDevice.sendMessage(dm);
        }
    }

    @Override
    public boolean processData() {
        log.info("=====================开始进行停车采集=====================");
        Map<String, Integer> parkStateMap = new HashMap<>();
        JSONObject parkParam = new JSONObject();
        parkParam.set("status", 1);
        JSONObject parkObject = sendPost(ip + parkURL, JSONUtil.toJsonStr(parkParam));
        JSONObject parkResult = parkObject.getJSONObject("result");
        if (parkResult != null) {
            JSONArray parkItem = parkResult.getJSONArray("item");
            for (int i = 0; i < parkItem.size(); i++) {
                JSONObject park = parkItem.getJSONObject(i);
                Long parkId = park.getLong("id");
                int totalParkingLot = park.getInt("totalParkingLot");
                JSONObject spaceParam = new JSONObject();
                spaceParam.set("pageIndex", 1);
                spaceParam.set("maxResultCount", totalParkingLot);
                spaceParam.set("queryDto", new JSONObject() {{
                    set("parkId", parkId);
                }});
                JSONObject spaceObject = sendPost(ip + spaceURL, JSONUtil.toJsonStr(spaceParam));
                JSONObject spaceResult = spaceObject.getJSONObject("result");
                if (spaceResult != null) {
                    JSONArray spaceItem = spaceResult.getJSONArray("item");
                    for (int j = 0; j < spaceItem.size(); j++) {
                        JSONObject space = spaceItem.getJSONObject(j);
                        String no = space.getStr("no");
                        int parkingLotStatus = space.getInt("parkingLotStatus");
                        parkStateMap.put(no, parkingLotStatus);
                    }
                }
            }
        }
        // 车位状态 0:离线 1:占用 2:空闲 3:预约 4:禁用 5:未绑定
        log.info("parkStateMap: {}", JSONUtil.toJsonStr(parkStateMap));
        parkStateMap.forEach((no, state) -> {
            // 1.采集故障点位数据
            List<DeviceMessage> failStatusList = deviceParamListMap.get(no.concat("_failurestatus"));
            if (!CollectionUtils.isEmpty(failStatusList)) {
                for (DeviceMessage failStatus : failStatusList) {
                    if (state == 0) {
                        failStatus.setValue("1");
                    } else {
                        failStatus.setValue("0");
                    }
                    sendMessage(failStatus);
                    log.info("停车采集发送故障状态数据：{}", JSON.toJSONString(failStatus));
                }
            }
            // 2.采集在离线点位数据
            List<DeviceMessage> onlineStatusList = deviceParamListMap.get(no.concat("_onlinestatus"));
            if (!CollectionUtils.isEmpty(onlineStatusList)) {
                for (DeviceMessage onlineStatus : onlineStatusList) {
                    if (state == 0) {
                        onlineStatus.setValue("0");
                    } else {
                        onlineStatus.setValue("1");
                    }
                    sendMessage(onlineStatus);
                    log.info("停车采集发送在离线状态数据：{}", JSON.toJSONString(onlineStatus));
                }
            }
            // 3.采集占用点位数据
            List<DeviceMessage> occupyStatusList = deviceParamListMap.get(no.concat("_occupystatus"));
            if (!CollectionUtils.isEmpty(occupyStatusList)) {
                for (DeviceMessage occupyStatus : occupyStatusList) {
                    if (state == 1) {
                        occupyStatus.setValue("1");
                    } else {
                        occupyStatus.setValue("0");
                    }
                    sendMessage(occupyStatus);
                    log.info("停车采集发送占用状态数据：{}", JSON.toJSONString(occupyStatus));
                }
            }
        });
        log.info("=====================停车采集完成=====================");
        return true;
    }

    @Override
    public void dispatchCommand(String meter, Integer funcid, String value, String message) {
    }

    @Override
    public boolean processData(String... obj) throws Exception {
        return false;
    }

    public static JSONObject sendPost(String url, String formData) {
        HttpURLConnection connection = null;
        BufferedReader reader = null;
        try {
            URL urlObj = new URL(url);
            connection = (HttpURLConnection) urlObj.openConnection();
            connection.setRequestMethod("POST");
            connection.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            connection.setDoOutput(true);
            try (OutputStream os = connection.getOutputStream()) {
                byte[] input = formData.getBytes(StandardCharsets.UTF_8);
                os.write(input, 0, input.length);
            }
            int responseCode = connection.getResponseCode();
            if (responseCode == HttpURLConnection.HTTP_OK) {
                reader = new BufferedReader(new InputStreamReader(connection.getInputStream()));
                StringBuilder response = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    response.append(line);
                }
                if (StringUtils.isNotBlank(response.toString())) {
                    return new JSONObject(response.toString());
                }
            }
        } catch (Exception e) {
            log.error("接口【" + url + "】调用失败，" + e.getMessage(), e);
        } finally {
            if (reader != null) {
                try {
                    reader.close();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
            if (connection != null) {
                connection.disconnect();
            }
        }
        return new JSONObject();
    }

//    public static void main(String[] args) {
//        JSONObject jsonObject = new JSONObject();
//        JSONObject aa = jsonObject.getJSONObject("aa");
//        System.out.println(aa == null);
//    }

}
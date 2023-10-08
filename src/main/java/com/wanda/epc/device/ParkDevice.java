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

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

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

    @Value("${park.key}")
    private String key;

    @Value("${park.ip}")
    private String ip;

    @Value("${park.version}")
    private String version;

    @Value("${park.secret}")
    private String secret;

    @Value("${park.timestamp}")
    private String timestamp;

    /**
     * 获取车位状态
     */
    private static String parkURL = "/mpgs/api/parkingSpace/getParkingSpaceInfo";

    @Override
    public void sendMessage(DeviceMessage dm) {
        if (dm != null) {
            commonDevice.sendMessage(dm);
        }
    }

    @Override
    public boolean processData() {
        log.info("=====================开始进行停车采集=====================");
        // 接口地址
        String apiUrl = ip + "/mpgs/api/parkingSpace/getParkingSpaceInfo";
        timestamp = StringUtils.isBlank(timestamp) ? generateTimestamp() : timestamp;

        try {
            URL url = new URL(apiUrl);
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("POST");
            connection.setDoInput(true);
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type", "multipart/form-data; boundary=---------------------------1234567890");
            OutputStream outputStream = connection.getOutputStream();
            PrintWriter writer = new PrintWriter(new OutputStreamWriter(outputStream, StandardCharsets.UTF_8), true);
            addFormField(writer, "key", key);
            addFormField(writer, "timestamp", timestamp);
            addFormField(writer, "version", version);
            addFormField(writer, "recordStart", "1");
            addFormField(writer, "pageSize", "1000");
            // 计算并添加 sign 字段到请求体
            List<String> params = new ArrayList<>();
            params.add("key=" + key);
            params.add("timestamp=" + timestamp);
            params.add("version=" + version);
            Collections.sort(params);
            StringBuffer sb = new StringBuffer();
            for (String param : params) {
                sb.append(param).append("&");
            }
            sb.append("secret=").append(secret);
            addFormField(writer, "sign", calculateMD5(sb.toString()));

            writer.println("-----------------------------1234567890--");
            writer.flush();
            writer.close();
            int responseCode = connection.getResponseCode();
            BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream()));
            String line;
            StringBuilder response = new StringBuilder();
            while ((line = reader.readLine()) != null) {
                response.append(line);
            }
            reader.close();

            if (responseCode == HttpURLConnection.HTTP_OK) {
                JSONObject rootObject = new JSONObject(response);
                System.err.println(JSONUtil.toJsonStr(rootObject));
                // 检查ret是否等于0并且data中的list是否有数据
                if (Objects.equals(rootObject.getInt("ret"), 0)) {
                    JSONObject dataObject = rootObject.getJSONObject("data");
                    JSONArray listArray = dataObject.getJSONArray("list");
                    if (!listArray.isEmpty()) {
                        for (Object item : listArray) {
                            JSONObject parkingSpace = (JSONObject) item;
                            String parkingSpaceNumber = parkingSpace.getStr("parkingSpaceNumber");
                            Integer parkingSpaceStatus = parkingSpace.getInt("parkingSpaceStatus");
                            // 1.采集占用点位数据
                            List<DeviceMessage> occupyStatusList = deviceParamListMap.get(parkingSpaceNumber.concat("_occupystatus"));
                            if (!CollectionUtils.isEmpty(occupyStatusList)) {
                                for (DeviceMessage occupyStatus : occupyStatusList) {
                                    if (Objects.equals(parkingSpaceStatus, 1)) {
                                        occupyStatus.setValue("1");
                                    } else {
                                        occupyStatus.setValue("0");
                                    }
                                    sendMessage(occupyStatus);
                                    log.info("停车采集发送占用状态数据：{}", JSON.toJSONString(occupyStatus));
                                }
                            }
                            // 2.采集故障点位数据
                            List<DeviceMessage> failStatusList = deviceParamListMap.get(parkingSpaceNumber.concat("_failurestatus"));
                            if (!CollectionUtils.isEmpty(failStatusList)) {
                                for (DeviceMessage failStatus : failStatusList) {
                                    failStatus.setValue("0");
                                    sendMessage(failStatus);
                                    log.info("停车采集发送故障状态数据：{}", JSON.toJSONString(failStatus));
                                }
                            }
                            // 3.采集在离线点位数据
                            List<DeviceMessage> onlineStatusList = deviceParamListMap.get(parkingSpaceNumber.concat("_onlinestatus"));
                            if (!CollectionUtils.isEmpty(onlineStatusList)) {
                                for (DeviceMessage onlineStatus : onlineStatusList) {
                                    onlineStatus.setValue("1");
                                    sendMessage(onlineStatus);
                                    log.info("停车采集发送在离线状态数据：{}", JSON.toJSONString(onlineStatus));
                                }
                            }
                        }
                    }
                } else {
                    log.error("请求失败，服务器返回：{}", response.toString());
                }
            } else {
                log.error("请求失败，服务器返回：{}", response.toString());
            }
            connection.disconnect();
        } catch (Exception e) {
            log.error(e.getMessage(), e);
        }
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

    public String calculateMD5(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] messageDigest = md.digest(input.getBytes());
            StringBuilder hexString = new StringBuilder();
            for (byte b : messageDigest) {
                hexString.append(String.format("%02x", b));
            }
            return hexString.toString().toUpperCase();
        } catch (NoSuchAlgorithmException e) {
            e.printStackTrace();
            return null;
        }
    }

    public String generateTimestamp() {
        Instant instant = Instant.now();
        ZoneId zone = ZoneId.of("UTC");
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyyMMddHHmmss").withZone(zone);
        return formatter.format(instant);
    }

    public void addFormField(PrintWriter writer, String fieldName, String fieldValue) {
        writer.println("-----------------------------1234567890");
        writer.println("Content-Disposition: form-data; name=\"" + fieldName + "\"");
        writer.println();
        writer.println(fieldValue);
    }

}
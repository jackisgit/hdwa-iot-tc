package com.wanda.epc.device;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.JSONPath;
import com.wanda.epc.device.utils.TokenGenerateUtil;
import com.wanda.epc.param.DeviceMessage;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * @author liurs
 * @description 车安停车子系统对接
 * @date 2024/01/24
 */
@Slf4j
@Service
public class CarsafeParkDevice extends BaseDevice {

    @Value("${park.secret}")
    private String privateKey;

    @Value("${park.queryStatusUrl}")
    private String statusUrl;

    @Override
    public void sendMessage(DeviceMessage dm) {
        if (dm != null) {
            commonDevice.sendMessage(dm);
        }
    }

    @Override
    public boolean processData(){
        List<JSONObject> parkStateList = parkStateList();
        if (!CollectionUtils.isEmpty(parkStateList)) {
            parkStateList.forEach(parkState->{
                String no = parkState.getString("no");
                //-1:未知，0:空位，1:占位，2:异常
                String status = parkState.getString("status");
                List<DeviceMessage> failStatusList = deviceParamListMap.get(no+"_failurestatus");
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
                List<DeviceMessage> onlineStatusList = deviceParamListMap.get(no+"_onlinestatus");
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
                List<DeviceMessage> occupyStatusList = deviceParamListMap.get(no+"_occupystatus");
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

    /**
     * @description 门禁列表
     * @author LianYanFei
     * @date 2023/7/28
     */
    public List<JSONObject> parkStateList() {
        try {
            // 获取当前日期时间
            LocalDateTime currentDateTime = LocalDateTime.now();
            // 定义日期时间格式
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
            // 格式化当前日期时间为指定格式的字符串
            String nowDateTime = currentDateTime.format(formatter);
            Map<String, Object> validateMap = new HashMap<String, Object>();
            validateMap.put("from", "UT");
            validateMap.put("timestamp", nowDateTime);
            validateMap.put("nonce", String.valueOf(randomMath()));
            String signing = TokenGenerateUtil.signing(validateMap);
            String sign = TokenGenerateUtil.encode(signing, privateKey);
            validateMap.put("sign", sign);
            validateMap.put("branchno", "1");
            validateMap.put("queryFormat", null);
            validateMap.put("data", null);
            String postString = JSONObject.toJSONString(validateMap);
            String result = TokenGenerateUtil.sendPost(statusUrl, postString);
            log.info("车位列表结果集：{}", result);
            if (StringUtils.isNotBlank(result)) {
                List<JSONObject> deviceStateList = (List) JSONPath.eval(result, "$.data");
                return deviceStateList;
            }
        } catch (Exception e) {
            log.error("门禁门状态列表结果集异常", e);
        }
        return null;
    }


    public int randomMath() {
        // 创建一个Random对象
        Random random = new Random();

        // 生成0到99之间的随机数
        int randomNumber = random.nextInt(100); // 0到99的范围，不包括100

        return randomNumber;
    }
}

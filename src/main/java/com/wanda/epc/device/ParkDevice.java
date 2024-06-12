package com.wanda.epc.device;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.wanda.epc.param.DeviceMessage;
import com.wanda.epc.util.OkHttpClientUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.DigestUtils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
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
            //是否占用和故障
            getSpaceStatus().forEach(object -> {
                JSONObject data = (JSONObject) object;
                log.debug("停车采集数据：{}", data);

                //故障点位 2故障
                String spaceNo = data.getString("spaceNo");
                String status = data.getString("status");

                List<DeviceMessage> failStatusList = deviceParamListMap.get(spaceNo + "_faultStatus");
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
                //是否占用点位 0无车 1有车
                List<DeviceMessage> occupyStatusList = deviceParamListMap.get(spaceNo + "_isOccupy");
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
    private JSONArray getSpaceStatus() throws Exception {
        JSONObject params = new JSONObject();
        JSONObject data = new JSONObject();
        long timeMillis = System.currentTimeMillis();
        String cmd = "getSpaceStatus";
        data.put("areaId", -1);
        data.put("floorId", -1);
        params.put("data", data);
        params.put("cmd", cmd);
        params.put("ts", timeMillis);
        params.put("appCode", appCode);
        String sign = DigestUtils.md5DigestAsHex((cmd + timeMillis + appCode + secret).getBytes(StandardCharsets.UTF_8));
        params.put("sign", sign);
        JSONObject jsonObject = OkHttpClientUtil.httpPost(params, url + getSpaceStatus);
        return jsonObject.getJSONArray("content");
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

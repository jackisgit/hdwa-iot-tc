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

    @Value("${park.getSpaceStatus}")
    private String getSpaceStatus;

    @Value("${park.getDeviceInfoPageStatus}")
    private String getDeviceInfoPageStatus;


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
                log.debug("停车采集数据-占用和故障：{}", data);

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
            //在离线
            getOnlineStatus().forEach(o -> {
                JSONObject data = (JSONObject) o;
                log.debug("停车采集数据-在离线状态：{}", data);
                //一个ip对应多个设备
                String ip = data.getString("deviceAddrIp");
                //在线状态 0离线 1在线
                String onlineStatus = data.getString("onlineStatus");

                List<DeviceMessage> onlineStatusList = deviceParamListMap.get(ip + "_onlineStatus");
                if (!CollectionUtils.isEmpty(onlineStatusList)) {
                    for (DeviceMessage status : onlineStatusList) {
                        if ("1".equals(onlineStatus)) {
                            status.setValue("1");
                        } else {
                            status.setValue("0");
                        }
                        sendMessage(status);
                        log.info("停车采集发送在在离线状态数据：{}", JSON.toJSONString(status));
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


    /**
     * 探测器在离线查询
     *
     * @return
     */
    private JSONArray getOnlineStatus() throws Exception {
        JSONObject params = new JSONObject();
        JSONObject data = new JSONObject();
        long timeMillis = System.currentTimeMillis();
        String cmd = "getDeviceInfoPageStatus";
        data.put("pageNumber", 1);
        data.put("pageSize", 100);
        params.put("data", data);
        params.put("cmd", cmd);
        params.put("ts", timeMillis);
        params.put("appCode", appCode);
        String sign = DigestUtils.md5DigestAsHex((cmd + timeMillis + appCode + secret).getBytes(StandardCharsets.UTF_8));
        params.put("sign", sign);
        //先查询总共页数
        JSONObject jsonObject = OkHttpClientUtil.httpPost(params, url + getDeviceInfoPageStatus);
        int totalPage = jsonObject.getJSONObject("content").getInteger("totalPage");

        JSONArray allData = new JSONArray();
        //查询所有数据
        for (int i = 1; i <= totalPage; i++) {
            data.put("pageNumber", i);
            params.put("data", data);
            timeMillis = System.currentTimeMillis();
            params.put("ts", timeMillis);
            sign = DigestUtils.md5DigestAsHex((cmd + timeMillis + appCode + secret).getBytes(StandardCharsets.UTF_8));
            params.put("sign", sign);
            jsonObject = OkHttpClientUtil.httpPost(params, url + getDeviceInfoPageStatus);
            JSONArray jsonArray = jsonObject.getJSONObject("content").getJSONArray("records");
            allData.addAll(jsonArray);
        }
        return allData;
    }


    @Override
    public void dispatchCommand(String meter, Integer funcid, String value, String message) {
    }

    @Override
    public boolean processData(String... obj) {
        return false;
    }

}

package com.wanda.epc.device;

import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import com.alibaba.fastjson.JSON;
import com.wanda.epc.param.DeviceMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import javax.annotation.Resource;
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

    @Resource
    private ArtemisPost artemisPost;

    @Value("${epc.gcId}")
    private String gcId;

    @Value("${epc.gatewayId}")
    private String gatewayId;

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
            JSONObject jsonObject = new JSONObject(artemisPost.callPostApiGetParkList());
            System.err.println(jsonObject);
            if (Objects.equals(jsonObject.getInt("code"), 0)) {
                JSONObject dataObject = jsonObject.getJSONObject("data");
                JSONArray listArray = dataObject.getJSONArray("list");
                if (!listArray.isEmpty()) {
                    for (Object item : listArray) {
                        JSONObject park = (JSONObject) item;
                        String spaceNo = park.getStr("spaceNo");
                        Integer state = park.getInt("state");
                        // 1.采集占用点位数据
                        List<DeviceMessage> occupyStatusList = deviceParamListMap.get(spaceNo.concat("_occupystatus"));
                        if (!CollectionUtils.isEmpty(occupyStatusList)) {
                            for (DeviceMessage occupyStatus : occupyStatusList) {
                                if (Objects.equals(state, 1)) {
                                    occupyStatus.setValue("1");
                                } else {
                                    occupyStatus.setValue("0");
                                }
                                sendMessage(occupyStatus);
                                log.info("停车采集发送占用状态数据：{}", JSON.toJSONString(occupyStatus));
                            }
                        }
                        // 2.采集故障点位数据
                        List<DeviceMessage> failStatusList = deviceParamListMap.get(spaceNo.concat("_failurestatus"));
                        if (!CollectionUtils.isEmpty(failStatusList)) {
                            for (DeviceMessage failStatus : failStatusList) {
                                failStatus.setValue("0");
                                sendMessage(failStatus);
                                log.info("停车采集发送故障状态数据：{}", JSON.toJSONString(failStatus));
                            }
                        }
                        // 3.采集在离线点位数据
                        List<DeviceMessage> onlineStatusList = deviceParamListMap.get(spaceNo.concat("_onlinestatus"));
                        if (!CollectionUtils.isEmpty(onlineStatusList)) {
                            for (DeviceMessage onlineStatus : onlineStatusList) {
                                onlineStatus.setValue("1");
                                sendMessage(onlineStatus);
                                log.info("停车采集发送在离线状态数据：{}", JSON.toJSONString(onlineStatus));
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            log.error("车位状态采集失败, " + e.getMessage(), e);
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

}
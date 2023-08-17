package com.wanda.epc.device;

import cn.hutool.json.JSONUtil;
import com.wanda.epc.param.DeviceMessage;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * @author chenxin
 * @version 1.0
 * @project iot-epc-module
 * @description 达海停车采集
 * @date 2023/6/14 19:36:03
 */
@Slf4j
@Service
public class DahaiParkDevice extends BaseDevice {

    @Autowired
    private CommonDevice commonDevice;

    @Autowired
    private JdbcTemplate sqlServerJdbcTemple;


    @Override
    public void sendMessage(DeviceMessage dm) {
        //如果数据变化则，发送emqx
        if (dm != null) {
//            log.info("==============DeviceMessage: {}", JSONUtil.toJsonStr(dm));
            commonDevice.sendMessage(dm);
        }
    }

    @Override
    public boolean processData() throws Exception {
        //查询车位的状态信息
        String sql = "select ID,DeviceID,DeviceNO,CarPlaceNO,CarPlaceState from dbo.PG_CARPLACE";
        List<Map<String, Object>> maps = sqlServerJdbcTemple.queryForList(sql);
        log.info("maps: {}", JSONUtil.toJsonStr(maps));
        if (!CollectionUtils.isEmpty(maps)) {
            for (Map<String, Object> map : maps) {
                // 车位编号
                String deviceID = map.get("DeviceID").toString();
                // 车位状态0空位，1占用
                String carUse = map.get("CarPlaceState").toString();
                //1.采集占用点位数据
                List<DeviceMessage> occupyStatusList = deviceParamListMap.get(deviceID.concat("_occupystatus"));
                if (!CollectionUtils.isEmpty(occupyStatusList)) {
                    for (DeviceMessage occupyStatus : occupyStatusList) {
                        String opratorStatusString = occupyStatus.getOpratorStatusString();
                        if (StringUtils.isNotBlank(opratorStatusString)) {
                            occupyStatus.setValue(carUse);
                            sendMessage(occupyStatus);
                        } else {
                            if (carUse.equals("0")) {
                                occupyStatus.setValue("0");
                                sendMessage(occupyStatus);
                            } else {
                                occupyStatus.setValue("1");
                                sendMessage(occupyStatus);
                            }
                        }
                        log.info("获取{}号车位占用状态：{}", deviceID, Objects.equals(occupyStatus.getValue(), "0") ? "空闲" : "占用");
                    }
                }
                //2.采集故障点位数据
                List<DeviceMessage> failStatusList = deviceParamListMap.get(deviceID.concat("_failurestatus"));
                if (!CollectionUtils.isEmpty(failStatusList)) {
                    for (DeviceMessage failStatus : failStatusList) {
                        failStatus.setValue("0");
                        sendMessage(failStatus);
                        log.info("获取{}号车位故障状态：{}", deviceID, Objects.equals(failStatus.getValue(), "0") ? "正常" : "故障");
                    }
                }
                //3.采集在离线点位数据
                List<DeviceMessage> onlineStatusList = deviceParamListMap.get(deviceID.concat("_onlinestatus"));
                if (!CollectionUtils.isEmpty(onlineStatusList)) {
                    for (DeviceMessage onlineStatus : onlineStatusList) {
                        onlineStatus.setValue("1");
                        sendMessage(onlineStatus);
                        log.info("获取{}号车位在离线状态：{}", deviceID, Objects.equals(onlineStatus.getValue(), "0") ? "离线" : "在线");
                    }
                }
            }
        }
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
package com.wanda.epc.device;

import cn.hutool.json.JSONUtil;
import com.alibaba.fastjson.JSON;
import com.wanda.epc.param.DeviceMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.util.List;
import java.util.Map;

/**
 * @author LianYanFei
 * @version 1.0
 * @project iot-epc-module
 * @description 车安停车采集
 * @date 2023/3/30 14:56:03
 */
@Slf4j
@Service
public class CheanParkDevice extends BaseDevice {

    @Autowired
    private CommonDevice commonDevice;

    @Autowired
    private JdbcTemplate sqlServerJdbcTemple;

    @Value("${epc.gcId}")
    private String gcId;


    @Override
    public void sendMessage(DeviceMessage dm) {
        //如果数据变化则，发送emqx
        if (dm != null) {
            log.info("==============DeviceMessage: {}", JSONUtil.toJsonStr(dm));
            commonDevice.sendMessage(dm);
        }
    }

    @Override
    public boolean processData() throws Exception {
        //查询车位的状态信息
        String sql = "select ParkLotNo,Status from dbo.PLS_ParkLotStatus";
        List<Map<String, Object>> maps = sqlServerJdbcTemple.queryForList(sql);
        log.info("车位数据查询：{}", JSONUtil.toJsonStr(maps));
        log.info("车位数据条数：{}", maps.size());
        if (!CollectionUtils.isEmpty(maps)) {
            for (Map<String, Object> map : maps) {
                // 车位编号
                String parkLotNo = map.get("ParkLotNo").toString();
                // 车位状态   0代表空闲 1代表占用 2代表异常 -1代表未知
                String status = map.get("Status").toString();
                // 采集故障点位数据
                List<DeviceMessage> failStatusList = deviceParamListMap.get(parkLotNo.concat("_faultStatus"));
                if (!CollectionUtils.isEmpty(failStatusList)) {
                    for (DeviceMessage failStatus : failStatusList) {
                        if (status.equals("2") || status.equals("-1")) {
                            failStatus.setValue("1");
                        } else {
                            failStatus.setValue("0");
                        }
                        log.info("停车采集发送故障状态数据：{}", JSON.toJSONString(failStatus));
                        sendMessage(failStatus);
                    }
                }
                // 采集在离线点位数据
                List<DeviceMessage> onlineStatusList = deviceParamListMap.get(parkLotNo.concat("_onlineStatus"));
                if (!CollectionUtils.isEmpty(onlineStatusList)) {
                    for (DeviceMessage onlineStatus : onlineStatusList) {
                        if (status.equals("2") || status.equals("-1")) {
                            onlineStatus.setValue("0");
                        } else {
                            onlineStatus.setValue("1");
                        }
                        log.info("停车采集发送在离线状态数据：{}", JSON.toJSONString(onlineStatus));
                        sendMessage(onlineStatus);
                    }
                }
                // 采集占用点位数据
                List<DeviceMessage> occupyStatusList = deviceParamListMap.get(parkLotNo.concat("_isOccupy"));
                if (!CollectionUtils.isEmpty(occupyStatusList)) {
                    for (DeviceMessage occupyStatus : occupyStatusList) {
                        if (status.equals("0")) {
                            occupyStatus.setValue("0");
                        } else {
                            occupyStatus.setValue("1");
                        }
                        log.info("停车采集发送占用状态数据：{}", JSON.toJSONString(occupyStatus));
                        sendMessage(occupyStatus);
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
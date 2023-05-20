package com.wanda.epc.device;

import com.alibaba.fastjson.JSON;
import com.wanda.epc.param.DeviceMessage;
import com.wanda.epc.util.ConvertUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * @author LianYanFei
 * @version 1.0
 * @project iot_epc
 * @description 艾科停车探测器采集
 * @date 2023/1/28 14:26:36
 */
@Slf4j
@Service
public class AkeParkDevice extends BaseDevice {


    @Autowired
    private CommonDevice commonDevice;

    @Autowired
    private JdbcTemplate jdbcTemplate;


    @Override
    public void sendMessage(DeviceMessage dm) {
        //如果数据变化则，发送emqx
        if (dm != null) {
            commonDevice.sendMessage(dm);
        }

    }

    @Override
    public boolean processData() throws Exception {
        //查询车位的状态信息
        String sql = "SELECT parkingSpaceId,parkingSpaceInuse,detectorStatus FROM detailparkingspacemess";
        List<Map<String, Object>> maps = jdbcTemplate.queryForList(sql);
        log.info("查询车位信息：{}", maps.size());
        if (CollectionUtils.isEmpty(maps)) {
            return false;
        }
        for (Map<String, Object> map : maps) {
            //信息点
            String itemNo = map.get("parkingSpaceId").toString();
            //车位占用状态 0 代表空闲 1 代表占用
            String parkingSpaceInuse = map.get("parkingSpaceInuse").toString();
            //故障状态 0 代表正常 1 代表故障
            String detectorStatus = map.get("detectorStatus").toString();
            //1.车位占用状态
            List<DeviceMessage> deviceMessagesParkingSpaceInuseList = deviceParamListMap.get(itemNo.concat("_parkingSpaceInuse"));
            if (!CollectionUtils.isEmpty(deviceMessagesParkingSpaceInuseList)) {
                for (DeviceMessage deviceMessage : deviceMessagesParkingSpaceInuseList) {
                    deviceMessage.setValue(parkingSpaceInuse);
                    log.info("艾科停车采集发送车位占用状态数据：{}", JSON.toJSONString(deviceMessage));
                    sendMessage(deviceMessage);
                }
            }
            // 2.车位故障状态
            List<DeviceMessage> deviceMessagesDetectorStatusList = deviceParamListMap.get(itemNo.concat("_detectorStatus"));
            if (!CollectionUtils.isEmpty(deviceMessagesDetectorStatusList)) {
                for (DeviceMessage deviceMessage : deviceMessagesDetectorStatusList) {
                    deviceMessage.setValue(detectorStatus);
                    log.info("艾科停车采集发送车位故障状态数据：{}", JSON.toJSONString(deviceMessage));
                    sendMessage(deviceMessage);
                }
            }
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
}
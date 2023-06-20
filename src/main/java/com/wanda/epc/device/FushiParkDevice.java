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
 * @description 富士停车采集
 * @date 2023/6/14 19:36:03
 */
@Slf4j
@Service
public class FushiParkDevice extends BaseDevice {


    @Autowired
    private CommonDevice commonDevice;

    @Autowired
    private JdbcTemplate sqlServerJdbcTemple;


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
        String sql = "select * from dbo.CarReadTime";
        List<Map<String, Object>> maps = sqlServerJdbcTemple.queryForList(sql);
        if (!CollectionUtils.isEmpty(maps)) {
            for (Map<String, Object> map : maps) {
                // 车位编号
                String carParkNo = map.get("CarParkNo").toString();
                // 车位状态0空位，1占用，2故障
                String carUse = map.get("CarUse").toString();
                //1.采集故障点位数据
                List<DeviceMessage> failStatusList = deviceParamListMap.get(carParkNo.concat("_failurestatus"));
                if (!CollectionUtils.isEmpty(failStatusList)) {
                    for (DeviceMessage failStatus : failStatusList) {
                        String opratorStatusString = failStatus.getOpratorStatusString();
                        if (StringUtils.isNotBlank(opratorStatusString)) {
                            failStatus.setValue(carUse);
                            sendMessage(failStatus);
                        } else {
                            if (carUse.equals("2")) {
                                failStatus.setValue("1");
                                sendMessage(failStatus);
                            } else {
                                failStatus.setValue("0");
                                sendMessage(failStatus);
                            }
                        }
                        log.info("获取{}号车位故障状态：{}", carParkNo, carUse.equals("2") ? "故障" : "正常");
                    }
                }
                //2.采集占用点位数据
                List<DeviceMessage> occupyStatusList = deviceParamListMap.get(carParkNo.concat("_occupystatus"));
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
                        log.info("获取{}号车位占用状态：{}", carParkNo, carUse.equals("0") ? "空闲" : "占用");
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
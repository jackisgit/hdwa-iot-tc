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
 * @author Liuruishuo
 * @version 1.0
 * @project iot_epc
 * @description 科拓停车探测器采集
 * @date 2023/4/16 14:26:36
 */
@Slf4j
@Service
public class KetuoParkDevice extends BaseDevice {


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
        String sql = "select * from dbo.infobusstate";
        List<Map<String, Object>> maps = sqlServerJdbcTemple.queryForList(sql);
        if (!CollectionUtils.isEmpty(maps)) {
            for (Map<String, Object> map : maps) {
                String state = map.get("state").toString();
                String addr = map.get("Addr").toString();
                // 采集占用点位数据
                List<DeviceMessage> stateInfoList = deviceParamListMap.get(addr.concat("_isOccupy"));
                if (!CollectionUtils.isEmpty(stateInfoList)) {
                    for (DeviceMessage stateInfo : stateInfoList) {
//                        if (!Objects.equals(state, "2")) {
//                            String opratorStatusString = stateInfo.getOpratorStatusString();
//                            if (StringUtils.isNotBlank(opratorStatusString)) {
//                                stateInfo.setValue(state);
//                            } else {
                                if (state.equals("0")) {
                                    stateInfo.setValue("0");
                                } else {
                                    stateInfo.setValue("1");
                                }
//                            }
                            log.info("获取{}号车位占用状态：{}", addr, state.equals("0") ? "空闲" : "占用");
//                        }
                        sendMessage(stateInfo);
                    }
                }
                // 采集故障点位数据
                List<DeviceMessage> falutInfoList = deviceParamListMap.get(addr.concat("_faultStatus"));
                if (!CollectionUtils.isEmpty(falutInfoList)) {
                    for (DeviceMessage falutInfo : falutInfoList) {
//                        String opratorStatusString = falutInfo.getOpratorStatusString();
//                        if (StringUtils.isNotBlank(opratorStatusString)) {
//                            falutInfo.setValue(state);
//                        } else {
                            if (state.equals("2")) {
                                falutInfo.setValue("1");
                            } else {
                                falutInfo.setValue("0");
                            }
//                        }
                        sendMessage(falutInfo);
                        log.info("获取{}号车位故障状态：{}", addr, state.equals("2") ? "故障" : "正常");
                    }
                }
                // 采集在离线点位数据
                List<DeviceMessage> onlineStatusList = deviceParamListMap.get(addr.concat("_onlineStatus"));
                if (!CollectionUtils.isEmpty(onlineStatusList)) {
                    for (DeviceMessage onlineStatus : onlineStatusList) {
//                        String opratorStatusString = onlineStatus.getOpratorStatusString();
//                        if (StringUtils.isNotBlank(opratorStatusString)) {
//                            onlineStatus.setValue(state);
//                        } else {
                            if (state.equals("2")) {
                                onlineStatus.setValue("0");
                            } else {
                                onlineStatus.setValue("1");
                            }
//                        }
                        sendMessage(onlineStatus);
                        log.info("获取{}号车位在离线状态：{}", addr, state.equals("2") ? "离线" : "在线");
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
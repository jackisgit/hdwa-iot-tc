package com.wanda.epc.device;

import cn.hutool.json.JSONUtil;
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
            commonDevice.sendMessage(dm);
        }
    }

    @Override
    public boolean processData() throws Exception {
        //查询车位的状态信息
        String sql = "select * from dbo.infobusstate";
        List<Map<String, Object>> maps = sqlServerJdbcTemple.queryForList(sql);
        log.info("=============maps: {}=============", JSONUtil.toJsonStr(maps));
        if (!CollectionUtils.isEmpty(maps)) {
            for (Map<String, Object> map : maps) {
                String state = map.get("state").toString();
                String addr = map.get("Addr").toString();
                //1.采集故障点位数据
                DeviceMessage stateInfo = deviceParamMap.get(addr.concat("_isOccupy"));
                if (Objects.nonNull(stateInfo)) {
                    if (state.equals("0")) {
                        stateInfo.setValue("0");
                        stateInfo.setUpdateTime(ConvertUtil.getNowDateTime("yyyyMMddHHmmss"));
                        sendMessage(stateInfo);
                    } else if (state.equals("1")) {
                        stateInfo.setValue("1");
                        stateInfo.setUpdateTime(ConvertUtil.getNowDateTime("yyyyMMddHHmmss"));
                        sendMessage(stateInfo);
                    }
                    log.info("获取{}号车位状态：{}", addr, state.equals("0")?"空闲":"占用");
                }
                DeviceMessage falutInfo = deviceParamMap.get(addr.concat("_faultStatus"));
                if (Objects.nonNull(falutInfo)) {
                    if (state.equals("2")) {
                        falutInfo.setValue("1");
                        falutInfo.setUpdateTime(ConvertUtil.getNowDateTime("yyyyMMddHHmmss"));
                        sendMessage(falutInfo);
                    } else {
                        falutInfo.setValue("0");
                        falutInfo.setUpdateTime(ConvertUtil.getNowDateTime("yyyyMMddHHmmss"));
                        sendMessage(falutInfo);
                    }
                    log.info("获取{}号车位状态：{}", addr, state.equals("2")?"故障":"正常");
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
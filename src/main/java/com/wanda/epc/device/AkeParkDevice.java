package com.wanda.epc.device;

import cn.hutool.json.JSONUtil;
import com.alibaba.fastjson.JSON;
import com.wanda.epc.param.DeviceMessage;
import com.wanda.epc.util.ConvertUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * @author LianYanFei
 * @version 1.0
 * @project iot-epc-module
 * @description 艾科停车采集
 * @date 2023/3/30 14:56:03
 */
@Slf4j
@Service
public class AkeParkDevice extends BaseDevice {

    @Autowired
    private CommonDevice commonDevice;

    @Autowired
    private JdbcTemplate sqlServerJdbcTemple;

    @Value("${epc.gcId}")
    private String gcId;


    @Override
    public void sendMessage(DeviceMessage dm) {
        log.info("==============DeviceMessage: {}", JSONUtil.toJsonStr(dm));
        //如果数据变化则，发送emqx
        if (dm != null) {
            commonDevice.sendMessage(dm);
        }
    }

    @Override
    public boolean processData() throws Exception {
        //查询车位的状态信息
        String sql;
        // 呼市赛罕、石家庄裕华
        if (Objects.equals(gcId, "1501050050") || Objects.equals(gcId, "1301080090")) {
            sql = "select * from dbo.detector";
        } else {
            sql = "select * from dbo.show_detector";
        }
        List<Map<String, Object>> maps = sqlServerJdbcTemple.queryForList(sql);
        log.info("=============maps: {}=============", JSONUtil.toJsonStr(maps));
        if (!CollectionUtils.isEmpty(maps)) {
            for (Map<String, Object> map : maps) {
                //探测器在线状态   0：代表正常 1：代表离线 2：代表故障
                String detectorStatus = map.get("Status").toString();
                //车位占用状态 0 代表空闲 1 代表占用
                String occupy = map.get("Occupied").toString();
                String itemNo = map.get("ItemNo").toString();

                //1.采集故障点位数据
                DeviceMessage failStatus = deviceParamMap.get(itemNo.concat("_failurestatus"));
                if (Objects.nonNull(failStatus)) {
                    if (detectorStatus.equals("2")) {
                        failStatus.setValue("1");
                        failStatus.setUpdateTime(ConvertUtil.getNowDateTime("yyyyMMddHHmmss"));
                        log.info("艾科停车采集发送探头故障状态离线数据：{}", JSON.toJSONString(failStatus));
                        sendMessage(failStatus);
                    } else {
                        failStatus.setValue("0");
                        failStatus.setUpdateTime(ConvertUtil.getNowDateTime("yyyyMMddHHmmss"));
                        log.info("艾科停车采集发送探头故障状态在线数据：{}", JSON.toJSONString(failStatus));
                        sendMessage(failStatus);
                    }
                }
                //2.采集在离线点位数据
                DeviceMessage onlineStatus = deviceParamMap.get(itemNo.concat("_onlinestatus"));
                if (Objects.nonNull(onlineStatus)) {
                    if (!detectorStatus.equals("1")) {
                        onlineStatus.setValue("1");
                        onlineStatus.setUpdateTime(ConvertUtil.getNowDateTime("yyyyMMddHHmmss"));
                        log.info("艾科停车采集发送探头在线数据：{}", JSON.toJSONString(onlineStatus));
                        sendMessage(onlineStatus);
                    }
                    if (detectorStatus.equals("1")) {
                        onlineStatus.setValue("0");
                        onlineStatus.setUpdateTime(ConvertUtil.getNowDateTime("yyyyMMddHHmmss"));
                        log.info("艾科停车采集发送探头离线线数据：{}", JSON.toJSONString(onlineStatus));
                        sendMessage(onlineStatus);
                    }
                }
                //3.采集占用点位数据
                DeviceMessage occupyStatus = deviceParamMap.get(itemNo.concat("_occupystatus"));
                if (Objects.nonNull(occupyStatus)) {
                    if (occupy.equals("false")) {
                        occupyStatus.setValue("0");
                        occupyStatus.setUpdateTime(ConvertUtil.getNowDateTime("yyyyMMddHHmmss"));
                        log.info("艾科停车采集未占用车位数据：{}", JSON.toJSONString(occupyStatus));
                        sendMessage(occupyStatus);
                    }
                    if (occupy.equals("true")) {
                        occupyStatus.setValue("1");
                        occupyStatus.setUpdateTime(ConvertUtil.getNowDateTime("yyyyMMddHHmmss"));
                        log.info("艾科停车采集发送占用数据：{}", JSON.toJSONString(occupyStatus));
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
package com.wanda.epc.device;

import cn.hutool.json.JSONUtil;
import com.wanda.epc.dto.AkeParkDeviceDto;
import com.wanda.epc.mapper.AkeParkDeviceMapper;
import com.wanda.epc.param.DeviceMessage;
import com.wanda.epc.util.ConvertUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.util.List;
import java.util.Objects;

/**
 * @author Liuruishuo
 * @version 1.0
 * @project iot_epc
 * @description 艾科停车探测器采集(mysql版)
 * @date 2023/4/20 14:26:36
 */
@Slf4j
@Service
public class AkeParkDevice extends BaseDevice {


    @Autowired
    private CommonDevice commonDevice;

    @Autowired
    private AkeParkDeviceMapper akeParkDeviceMapper;

    @Override
    public void sendMessage(DeviceMessage dm) {
        if (dm != null) {
            commonDevice.sendMessage(dm);
        }
    }

    @Override
    public boolean processData(){
        List<AkeParkDeviceDto> akeParkDeviceDtoList = akeParkDeviceMapper.queryAkeParkDevice();
        log.info("=============akeParkDeviceDtoList: {}=============", JSONUtil.toJsonStr(akeParkDeviceDtoList));
        for (AkeParkDeviceDto akeParkDevice : akeParkDeviceDtoList) {
            String detectorId = akeParkDevice.getDetectorId();
            List<DeviceMessage> deviceMessageOnline = deviceParamListMap.get(detectorId+"_onlineStatus");
            if (!CollectionUtils.isEmpty(deviceMessageOnline)) {
                deviceMessageOnline.forEach(device -> {
                    if (Objects.nonNull(device)) {
                        device.setValue(akeParkDevice.getEnable());
                        device.setUpdateTime(ConvertUtil.getNowDateTime("yyyyMMddHHmmss"));
                        log.info("采集到{}号车位的在离线状态：{}", detectorId, akeParkDevice.getEnable());
                        sendMessage(device);
                    }
                });
            }
            List<DeviceMessage> deviceMessageIsOccupy = deviceParamListMap.get(detectorId+"_isOccupy");
            if (!CollectionUtils.isEmpty(deviceMessageIsOccupy)) {
                deviceMessageOnline.forEach(device -> {
                    if (Objects.nonNull(device)) {
                        device.setValue(akeParkDevice.getInuse());
                        device.setUpdateTime(ConvertUtil.getNowDateTime("yyyyMMddHHmmss"));
                        log.info("采集到{}号车位的占用状态：{}", detectorId, akeParkDevice.getInuse());
                        sendMessage(device);
                    }
                });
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
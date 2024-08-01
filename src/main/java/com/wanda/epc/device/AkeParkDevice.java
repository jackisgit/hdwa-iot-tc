package com.wanda.epc.device;

import com.wanda.epc.dto.AkeParkDeviceDto;
import com.wanda.epc.mapper.AkeParkDeviceMapper;
import com.wanda.epc.param.DeviceMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.util.List;

/**
 * @version 1.0
 * @description 艾科停车探测器采集(mysql版)
 * @date 2023/7/29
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
    public boolean processData() {
        //在离线状态/故障状态
        List<AkeParkDeviceDto> onlineStatus = akeParkDeviceMapper.queryOnlineStatus();
        log.info("=============探测器在离线数据: {}=============", onlineStatus.size());
        for (AkeParkDeviceDto akeParkDevice : onlineStatus) {
            String parkingSpaceId = akeParkDevice.getDetectorId();
            String value = akeParkDevice.getDeviceStatus();
            List<DeviceMessage> deviceMessageOnline = deviceParamListMap.get(parkingSpaceId + "_onlineStatus");
            if (!CollectionUtils.isEmpty(deviceMessageOnline)) {
                deviceMessageOnline.forEach(device -> {
                    //1在线，0离线，其它值不管
                    if ("0".equals(value) || "1".equals(value)) {
                        device.setValue(value);
                    }
                    log.info("采集到{}号车位的在离线状态：{}", parkingSpaceId, device.getValue());
                    sendMessage(device);
                });
            }
        }

        //占用状态
        List<AkeParkDeviceDto> isOccupied = akeParkDeviceMapper.queryIsOccupied();
        log.info("=============车位占用数据: {}=============", isOccupied.size());
        for (AkeParkDeviceDto akeParkDevice : isOccupied) {
            String parkingSpaceId = akeParkDevice.getDetectorId();
            List<DeviceMessage> deviceMessageIsOccupy = deviceParamListMap.get(parkingSpaceId + "_isOccupy");
            if (!CollectionUtils.isEmpty(deviceMessageIsOccupy)) {
                deviceMessageIsOccupy.forEach(device -> {
                    //1占用，0空闲
                    device.setValue(akeParkDevice.getParkingSpaceStatus());
                    log.info("采集到{}号车位的占用状态：{}", parkingSpaceId, device.getValue());
                    sendMessage(device);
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
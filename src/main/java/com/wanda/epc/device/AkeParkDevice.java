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
 * @author abao
 * @version 1.0
 * @project iot_epc
 * @description 艾科停车探测器采集(mysql版)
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
        List<AkeParkDeviceDto> akeParkDeviceDtoList = akeParkDeviceMapper.queryAkeParkDevice();
        log.info("采集到艾科停车探测器数据条数：{}", akeParkDeviceDtoList.size());
        for (AkeParkDeviceDto akeParkDevice : akeParkDeviceDtoList) {
            String parkingSpaceId = akeParkDevice.getParkingSpaceId();
            List<DeviceMessage> deviceMessageOnline = deviceParamListMap.get(parkingSpaceId + "_onlineStatus");
            if (!CollectionUtils.isEmpty(deviceMessageOnline)) {
                deviceMessageOnline.forEach(device -> {
                    log.info("采集到{}号车位的在离线状态（0:在线｜1:离线）：{}", parkingSpaceId, akeParkDevice.getDetectorStatus());
                    //0在线
                    if ("0".equals(akeParkDevice.getDetectorStatus())) {
                        device.setValue("1");
                    } else {
                        device.setValue("0");
                    }
                    sendMessage(device);
                });
            }
            List<DeviceMessage> deviceMessageIsOccupy = deviceParamListMap.get(parkingSpaceId + "_isOccupy");
            if (!CollectionUtils.isEmpty(deviceMessageIsOccupy)) {
                deviceMessageIsOccupy.forEach(device -> {
                    log.info("采集到{}号车位的占用状态：{}", parkingSpaceId, akeParkDevice.getParkingSpaceInuse());
                    device.setValue(akeParkDevice.getParkingSpaceInuse());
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
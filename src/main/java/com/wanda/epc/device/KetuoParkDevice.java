package com.wanda.epc.device;

import com.wanda.epc.dto.KetuoParkDeviceDto;
import com.wanda.epc.mapper.KetuoParkDeviceMapper;
import com.wanda.epc.param.DeviceMessage;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.util.List;

/**
 * @description 科拓停车探测器采集(mysql版)
 */
@Slf4j
@Service
public class KetuoParkDevice extends BaseDevice {


    @Autowired
    private CommonDevice commonDevice;

    @Autowired
    private KetuoParkDeviceMapper ketuoParkDeviceMapper;

    @Override
    public void sendMessage(DeviceMessage dm) {
        if (dm != null) {
            commonDevice.sendMessage(dm);
        }
    }

    @Override
    public boolean processData() {
        List<KetuoParkDeviceDto> ketuoParkDeviceDtoList = ketuoParkDeviceMapper.queryKetuoParkDevice();
        for (KetuoParkDeviceDto ketuoParkDevice : ketuoParkDeviceDtoList) {
            String parkingSpaceId = ketuoParkDevice.getBusNumber();
            log.info("采集到{}号车位的状态：{}", parkingSpaceId, ketuoParkDevice.getState());

            List<DeviceMessage> deviceMessageOnline = deviceParamListMap.get(parkingSpaceId + "_onlineStatus");
            if (!CollectionUtils.isEmpty(deviceMessageOnline)) {
                deviceMessageOnline.forEach(device -> {
                    if (StringUtils.isEmpty(ketuoParkDevice.getState()) || "2".equals(ketuoParkDevice.getState())) {
                        device.setValue("0");
                    } else {
                        device.setValue("1");
                    }
                    sendMessage(device);
                });
            }
            List<DeviceMessage> deviceMessageIsOccupy = deviceParamListMap.get(parkingSpaceId + "_isOccupy");
            if (!CollectionUtils.isEmpty(deviceMessageIsOccupy)) {
                deviceMessageIsOccupy.forEach(device -> {
                    if ("0".equals(ketuoParkDevice.getState())) {
                        device.setValue("0");
                    } else if ("1".equals(ketuoParkDevice.getState())) {
                        device.setValue("1");
                    }
                    sendMessage(device);
                });
            }
            List<DeviceMessage> deviceMessageFaultStatus = deviceParamListMap.get(parkingSpaceId + "_faultStatus");
            if (!CollectionUtils.isEmpty(deviceMessageFaultStatus)) {
                deviceMessageIsOccupy.forEach(device -> {
                    if ("2".equals(ketuoParkDevice.getState())) {
                        device.setValue("1");
                    } else {
                        device.setValue("0");
                    }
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
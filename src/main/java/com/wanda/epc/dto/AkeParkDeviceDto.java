package com.wanda.epc.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author Liurs
 * @version 1.0
 * @project iot-epc-module
 * @description 艾科停车
 * @date 2023/4/23 14:19:15
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class AkeParkDeviceDto {

    private String detectorId;

    private String id;

    private String enable;

    private String inuse;
}

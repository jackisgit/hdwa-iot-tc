package com.wanda.epc.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author abao
 * @version 1.0
 * @project iot-epc-module
 * @description 艾科停车
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class AkeParkDeviceDto {

    private String parkingSpaceId;

    private String parkingSpacecode;

    private String detectorAddr;

    private String guideRegionCode;

    private String parkingSpaceInuse;

    private String detectorStatus;
}

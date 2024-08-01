package com.wanda.epc.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;


/**
 * @author abao
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class AkeParkDeviceDto {

    private String detectorId;

    private String deviceStatus;

    private String parkingSpaceStatus;
}

package com.wanda.epc.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @version 1.0
 * @project iot-epc-module
 * @description 科拓
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class KetuoParkDeviceDto {

    private String id;

    private String busNumber;

    private String state;
}

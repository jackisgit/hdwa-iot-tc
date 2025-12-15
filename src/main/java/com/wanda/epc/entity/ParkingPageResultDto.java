package com.wanda.epc.entity;

import lombok.Data;

import java.util.List;

@Data
public class ParkingPageResultDto {

    /**
     * 总数据量
     */
    private Integer total;

    /**
     * 当前页数据
     */
    private List<PlaceParkingLotInfoDto> item;
}
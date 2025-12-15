package com.wanda.epc.entity;

import lombok.Data;

@Data
public class ParkingQueryDTO {
    /**
     * 是否查看全部数据
     */
    private Boolean isViewFullData;

    /**
     * 设备类型
     */
    private Integer deviceType;

    /**
     * IP 地址
     */
    private String ip;

    /**
     * 园区 ID
     */
    private Long parkId;

    /**
     * 楼层 ID
     */
    private Long floorId;

    /**
     * 区域 ID
     */
    private Long areaId;

    /**
     * 字段 O（注意：字段名不规范，建议确认含义）
     */
    private String o;

    /**
     * 车位编号
     */
    private String placeNO;

    /**
     * 设备名称 / 编号
     */
    private String device;
}

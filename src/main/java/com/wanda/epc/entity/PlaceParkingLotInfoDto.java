package com.wanda.epc.entity;

import lombok.Data;

import java.io.Serializable;

/**
 * 车位信息 DTO
 */
@Data
public class PlaceParkingLotInfoDto implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    private Long id;

    /**
     * 创建时间
     */
    private String creationTime;

    /**
     * 创建人
     */
    private String creatorId;

    /**
     * 最后修改时间
     */
    private String lastModificationTime;

    /**
     * 最后修改人
     */
    private String lastModifierId;

    /**
     * 是否删除
     */
    private Boolean isDeleted;

    /**
     * 删除人
     */
    private String deleterId;

    /**
     * 删除时间
     */
    private String deletionTime;

    /**
     * 对接平台ID
     */
    private String cloudId;

    /**
     * 车位编号
     */
    private String no;

    /**
     * 楼层ID
     */
    private Long floorId;

    /**
     * 车场名称
     */
    private String parkName;

    /**
     * 楼层名称
     */
    private String floorName;

    /**
     * 楼层编号
     */
    private String floorNO;

    /**
     * 区域ID
     */
    private Long areaId;

    /**
     * 区域名称
     */
    private String areaName;

    /**
     * 排序编号
     */
    private Long sortIndex;

    /**
     * 车位大小类型
     */
    private Long sizeType;

    /**
     * 车位产权类型
     */
    private Long propertyType;

    /**
     * 备注
     */
    private String remark;

    /**
     * 车位大小类型描述
     */
    private String sizeTypeDescription;

    /**
     * 是否有车位锁
     */
    private Boolean isHasLock;

    /**
     * 车位锁通讯地址
     */
    private String lockAddress;

    /**
     * 是否充电车位
     */
    private Boolean isCharging;

    /**
     * 是否支持预定
     */
    private Boolean isCanBook;

    /**
     * 是否VIP车位
     */
    private Boolean isVipPlace;

    /**
     * 是否可用
     */
    private Boolean isAvailable;

    /**
     * 是否可分享
     */
    private Boolean isShareable;

    /**
     * 是否绑定
     */
    private Boolean isBand;

    /**
     * 识别区域
     */
    private String recognitionAreaPoints;

    /**
     * 屏蔽区域
     */
    private String shieldingAreaPoints;

    /**
     * 地图X坐标
     */
    private Double mapX;

    /**
     * 地图Y坐标
     */
    private Double mapY;

    /**
     * 地图旋转角度
     */
    private Long mapAngle;

    /**
     * 地图ID
     */
    private Long mapId;

    /**
     * 车场ID
     */
    private Long parkId;

    /**
     * 车位状态 0:离线 1:占用 2:空闲 3:预约 4:禁用 5:未绑定
     */
    private Integer parkingLotStatus;

    /**
     * 车位状态描述
     */
    private String parkingLotStatusDescription;


    /**
     * 是否关联显示屏方向
     */
    private Boolean isScreenDirection;

    /**
     * 车位上停留的车牌号
     */
    private String plateNO;

    /**
     * 立体车库ID
     */
    private Long stereoGarageId;

    /**
     * 是否有车辆绑定
     */
    private Boolean isHaveWhiteList;
}
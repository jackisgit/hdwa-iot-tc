package com.wanda.epc.entity;

import com.alibaba.fastjson.JSONObject;
import lombok.Data;

@Data
public class ParkingPageQueryDTO {
    /**
     * 排序表达式（如：name asc）
     */
    private String sorting;

    /**
     * 跳过条数
     */
    private Integer skipCount;

    /**
     * 当前页码
     */
    private Integer pageIndex;

    /**
     * 每页数量
     */
    private Integer maxResultCount;

    /**
     * 查询条件
     */
    private JSONObject queryDto;

    /**
     * 排序字段
     */
    private String field;

    /**
     * 排序方式 asc / desc
     */
    private String order;
}

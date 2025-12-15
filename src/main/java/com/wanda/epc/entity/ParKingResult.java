package com.wanda.epc.entity;

import lombok.Data;

@Data
public class ParKingResult<T> {
    /**
     * success 为 false 时返回的错误信息
     */
    private String message;

    /**
     * 会话 ID
     */
    private Long sessionId;

    /**
     * 返回处理结果（数据由具体接口决定）
     */
    private T result;

    /**
     * 是否成功
     */
    private Boolean success;
}

package com.wanda.epc.mapper;

import com.wanda.epc.dto.AkeParkDeviceDto;
import org.springframework.stereotype.Repository;

import java.util.List;


/**
 * @description: 艾科停车mapper
 * @author: liurs
 * @create: 2022-11-08 15:36
 **/
@Repository
public interface AkeParkDeviceMapper {

    /**
     * 查询在离线状态
     *
     * @return
     */
    List<AkeParkDeviceDto> queryOnlineStatus();

    /**
     * 查询占用状态
     *
     * @return
     */
    List<AkeParkDeviceDto> queryIsOccupied();

}

package com.wanda.epc.mapper;

import com.wanda.epc.dto.AkeParkDeviceDto;
import org.springframework.stereotype.Repository;

import java.util.List;


/**
 * @author abao
 * @description: 艾科停车mapper
 **/
@Repository
public interface AkeParkDeviceMapper {

    /**
     * 查询艾科停车设备
     * @return
     */
    List<AkeParkDeviceDto> queryAkeParkDevice();

}

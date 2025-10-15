package com.wanda.epc.mapper;

import com.wanda.epc.dto.KetuoParkDeviceDto;
import org.springframework.stereotype.Repository;

import java.util.List;


/**
 * @description: 科拓停车mapper
 **/
@Repository
public interface KetuoParkDeviceMapper {

    List<KetuoParkDeviceDto> queryKetuoParkDevice();

}

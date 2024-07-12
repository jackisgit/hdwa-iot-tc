package com.wanda.epc.device;

import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import com.alibaba.fastjson.JSON;
import com.hikvision.artemis.sdk.ArtemisHttpUtil;
import com.hikvision.artemis.sdk.config.ArtemisConfig;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * <p>
 * 停车采集
 * </p>
 *
 * @author abao
 * @since 2024/7/11
 */
@Slf4j
@Component
public class ArtemisPost {

    @Value("${park.host}")
    private String host;

    @Value("${park.appKey}")
    private String appKey;

    @Value("${park.appSecret}")
    private String appSecret;

    @Value("${park.parkApi}")
    private String parkApi;

    /**
     * API网关的后端服务上下文为：/artemis
     */
    private static final String ARTEMIS_PATH = "/artemis";


    /**
     * 查询车位是否占用
     *
     * @return
     */
    public JSONArray callPostApiGetParkList() {
        ArtemisConfig config = new ArtemisConfig();
        config.setHost(host);
        config.setAppKey(appKey);
        config.setAppSecret(appSecret);
        final String getParkApi = ARTEMIS_PATH + parkApi;
        Map<String, String> path = new HashMap<String, String>(2) {
            {
                put("https://", getParkApi);
            }
        };

        Map<String, Integer> paramMap = new HashMap<>(16);
        paramMap.put("pageNo", 1);
        paramMap.put("pageSize", 500);
        String body = JSON.toJSON(paramMap).toString();
        String data = ArtemisHttpUtil.doPostStringArtemis(path, body, null, null, "application/json");
        JSONObject jsonObjectData = new JSONObject(data);
        if (!"0".equals(jsonObjectData.getStr("code"))) {
            log.error("调用接口失败：" + jsonObjectData);
            return new JSONArray();
        }

        JSONObject jsonObject = jsonObjectData.getJSONObject("data");
        // 总页数
        int totalPage = jsonObject.getInt("totalPage");
        // 车位列表
        JSONArray listArray = jsonObject.getJSONArray("list");
        JSONArray result = listArray;
        for (int i = 2; i <= totalPage; i++) {
            paramMap = new HashMap<>(16);
            paramMap.put("pageNo", i);
            paramMap.put("pageSize", 500);
            body = JSON.toJSON(paramMap).toString();
            data = ArtemisHttpUtil.doPostStringArtemis(path, body, null, null, "application/json");
            jsonObject = new JSONObject(data);
            listArray = jsonObject.getJSONObject("data").getJSONArray("list");
            result.addAll(listArray);
        }
        return result;
    }

}
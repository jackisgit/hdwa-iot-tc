package com.wanda.epc.device;

import cn.hutool.core.codec.Base64;
import cn.hutool.crypto.SecureUtil;
import cn.hutool.http.HttpRequest;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.TypeReference;
import com.wanda.epc.entity.ParKingResult;
import com.wanda.epc.entity.ParkingPageResultDto;
import com.wanda.epc.entity.PlaceParkingLotInfoDto;
import com.wanda.epc.param.DeviceMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.util.*;

@Service
@Slf4j
public class DeviceHandler extends BaseDevice {


    /**
     * 获取设备在线状态
     */
    private static final String getOnlineStatus = "/api/E8/place-parking-lot-info/get-page-list";


    @Value("${epc.host}")
    private String host;
    @Value("${epc.key}")
    private String key;
    @Value("${epc.password}")
    private String password;

    @Override
    public void sendMessage(DeviceMessage dm) {
        if (dm != null) {
            commonDevice.sendMessage(dm);
        }
    }

    /**
     * 构建请求头
     *
     * @param timestamp
     * @param sign
     * @param paramstr
     * @return
     */
    private Map<String, String> buildHeader(Long timestamp, String sign, boolean paramstr) {
        Map<String, String> header = new HashMap<>();
        header.put("key", key);
        header.put("timestamp", String.valueOf(timestamp));
        header.put("sign", sign);
        if (paramstr) {
            //如果为ge请求则按照接口说明增加随机数，这里写死123
            header.put("paramstr", "123");
        }
        return header;
    }

    @Override
    public boolean processData() {
        List<PlaceParkingLotInfoDto> allItems = queryAllParkingLots();
        allItems.forEach(item -> {
            String no = item.getNo();
            //车位状态 0:离线 1:占用 2:空闲 3:预约 4:禁用 5:未绑定
            Integer status = item.getParkingLotStatus();
            List<DeviceMessage> failStatusList = deviceParamListMap.get(no + "_faultStatus");
            if (!CollectionUtils.isEmpty(failStatusList)) {
                for (DeviceMessage failStatus : failStatusList) {
                    if (status == 0) {
                        failStatus.setValue("1");
                    } else {
                        failStatus.setValue("0");
                    }
                    sendMessage(failStatus);
                    log.info("停车采集发送在故障状态数据：{}", JSON.toJSONString(failStatus));
                }
            }
            List<DeviceMessage> onlineStatusList = deviceParamListMap.get(no + "_onlineStatus");
            if (!CollectionUtils.isEmpty(onlineStatusList)) {
                for (DeviceMessage onlineStatus : onlineStatusList) {
                    if (status == 0) {
                        onlineStatus.setValue("0");
                    } else {
                        onlineStatus.setValue("1");
                    }
                    sendMessage(onlineStatus);
                    log.info("停车采集发送在线状态数据：{}", JSON.toJSONString(onlineStatus));
                }
            }
            List<DeviceMessage> occupyStatusList = deviceParamListMap.get(no + "_isOccupy");
            if (!CollectionUtils.isEmpty(occupyStatusList)) {
                for (DeviceMessage occupyStatus : occupyStatusList) {
                    if (status == 1) {
                        occupyStatus.setValue("1");
                    } else if (status == 2) {
                        occupyStatus.setValue("0");
                    }
                    sendMessage(occupyStatus);
                    log.info("停车采集发送占用状态数据：{}", JSON.toJSONString(occupyStatus));
                }
            }

        });

        return true;
    }


    /**
     * 查询所有车位
     *
     * @return
     */
    public List<PlaceParkingLotInfoDto> queryAllParkingLots() {
        String url = host + getOnlineStatus;
        int pageIndex = 1;
        int pageSize = 1000;
        int total = -1;
        int fetchedCount = 0;

        // 用来保存所有分页数据
        List<PlaceParkingLotInfoDto> allItems = new ArrayList<>();

        while (true) {
            long currentTimeMillis = System.currentTimeMillis();
            String sign = postSign(url
                            + "maxResultCount=" + pageSize
                            + "&pageIndex=" + pageIndex
                    , currentTimeMillis);
            Map<String, String> header = buildHeader(currentTimeMillis, sign, false);

            // 1️⃣ 构造分页参数
            Map<String, Object> params = new HashMap<>();
            params.put("pageIndex", pageIndex);
            params.put("maxResultCount", pageSize);

            Map<String, Object> query = new HashMap<>();
            query.put("isViewFullData", false);
            params.put("queryDto", query);

            String body = Base64.encode(JSONObject.toJSONString(params));
            log.info("车位分页查询，第{}页，参数：{}", pageIndex, params);

            // 2️⃣ 请求接口
            String response = HttpRequest.post(url)
                    .body(body)
                    .contentType("application/json-patch+json,application/json,text/json,application/*+json")
                    .addHeaders(header)
                    .timeout(5000)
                    .execute()
                    .body();

            log.info("车位分页查询{}，第{}页，返回：{}", url, pageIndex, response);

            // 3️⃣ 反序列化返回结果
            ParKingResult<ParkingPageResultDto> result =
                    JSONObject.parseObject(
                            response,
                            new TypeReference<ParKingResult<ParkingPageResultDto>>() {
                            }
                    );

            // 4️⃣ 成功校验
            if (!Boolean.TRUE.equals(result.getSuccess())) {
                log.error("车位分页查询失败：{}", result.getMessage());
                break;
            }

            ParkingPageResultDto pageResult = result.getResult();
            if (pageResult == null) {
                log.info("第{}页 result 为空，终止分页", pageIndex);
                break;
            }

            // 5️⃣ total 只取一次
            if (total < 0) {
                total = pageResult.getTotal() == null ? 0 : pageResult.getTotal();
                log.info("车位总数 total={}", total);
                if (total == 0) {
                    break;
                }
            }

            List<PlaceParkingLotInfoDto> pageItem = pageResult.getItem();
            if (pageItem == null || pageItem.isEmpty()) {
                log.info("第{}页无数据，终止分页", pageIndex);
                break;
            }

            // 6️⃣ 累加数据
            allItems.addAll(pageItem);
            fetchedCount += pageItem.size();

            // 7️⃣ 是否查完（最关键）
            if (fetchedCount >= total) {
                log.info("分页完成，已获取 {} / {}", fetchedCount, total);
                break;
            }

            pageIndex++;
        }

        return allItems;
    }

    @Override
    public void dispatchCommand(String meter, Integer funcid, String value, String message) throws Exception {
    }

    @Override
    public boolean processData(String... obj) throws Exception {
        return false;
    }


    /**
     * get/delete请求鉴权
     * 第1步:  使用请求的完整url拼接时间戳后转换为大写
     * 第2步:  将第一步的大写字符串拼接secret
     * 第3步:  将第二部的字符串进行MD5加密
     * 第4步:  对第三步的字符串转换大写得到sign值
     *
     * @param url
     * @param timestamp
     * @return
     * @throws Exception
     */
    private String getOrDeleteSign(String url, Long timestamp) {
        //1.拼接上毫秒时间戳
        url = url + timestamp;
        //2.字符串转换为大写
        url = url.toUpperCase(Locale.ROOT);
        //3.大写字符串拼接secret
        url = url + password;
        //4.MD5加密
        url = SecureUtil.md5(url);
        //5.字符串转换为大写
        url = url.toUpperCase(Locale.ROOT);
        return url;
    }

    /**
     * post请求鉴权
     * <p>
     * 第1步：对请求的json数据按照key升序排序，并把排序后的key和它对应的value拼接成一个字符串: key1=value1&key2=value2最后拼接上毫秒时间戳key1=value1&key2=value2&timestamp=1696901995996
     * 第2步: 使用请求url拼接第1步数据
     * 第3步: 将第2步拼接字符串转换为大写
     * 第4步: 将第3步的大写字符串拼接secret
     * 第5步: 对第4步的字符串进行MD5加密
     * 第6步：将第5步字符串转换大写得到sign值
     *
     * @param url
     * @param timestamp
     * @return
     * @throws Exception
     */
    private String postSign(String url, Long timestamp) {
        //1.拼接上毫秒时间戳
        url = url + "&timestamp=" + timestamp;
        //2.字符串转换为大写
        url = url.toUpperCase(Locale.ROOT);
        //3.大写字符串拼接secret
        url = url + password;
        //4.MD5加密
        url = SecureUtil.md5(url);
        //5.字符串转换为大写
        url = url.toUpperCase(Locale.ROOT);
        return url;
    }
}

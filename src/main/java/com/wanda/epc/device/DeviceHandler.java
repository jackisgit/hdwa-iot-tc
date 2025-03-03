package com.wanda.epc.device;

import cn.hutool.core.codec.Base64;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpUtil;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.JSONPath;
import com.wanda.epc.param.DeviceMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import javax.crypto.Cipher;
import java.security.KeyFactory;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.X509EncodedKeySpec;
import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;


@Service
@Slf4j
public class DeviceHandler extends BaseDevice {

    public static final String ALARM_STATUS = "_alarmStatus";
    public static final String ONLINE_STATUS = "_onlineStatus";
    public static final String ISOCCUPY_STATUS = "_isOccupy";
    /**
     * 获取公钥URI
     */
    private static final String publicKeyURI = "/evo-apigw/evo-oauth/{0}/oauth/public-key";
    /**
     * 认证（获取token）URI
     */
    private static final String tokenURI = "/evo-apigw/evo-oauth/{0}/oauth/extend/token";

    @Resource
    private CommonDevice commonDevice;

    private Map<String, String> header = new HashMap<>();

    @Value("${park.host}")
    private String host;

    @Value("${park.client_id}")
    private String clientId;

    @Value("${park.client_secret}")
    private String clientSecret;

    @Value("${park.username}")
    private String username;

    @Value("${park.password}")
    private String password;

    @Value("${park.version}")
    private String version;

    private String publicKey;
    private String encryptedText;
    private String Authorization;


    /**
     * 获取在线状态
     */
    private final String getOnlineStatusUrl = "/evo-apigw/evo-brm/{0}/device/subsystem/page";

    /**
     * 获取车位是否占用
     */
    private final String getIsOccupyStatusUrl = "/evo-apigw/ipms/carport/list";

    /**
     * 初始化获取公钥、token、注册回调地址
     *
     * @throws Exception
     */
    @PostConstruct
    public void init() throws Exception {
        String url = host + MessageFormat.format(publicKeyURI, version);
        log.info("接口:{}", url);
        String publicKeyResult = HttpRequest.get(url).timeout(2000).execute().body();
        log.info("接口:{},返回值:{}", url, publicKeyResult);
        publicKey = String.valueOf(JSONPath.read(publicKeyResult, "$.data.publicKey"));
        encryptedText = baseEncrypt(publicKey, password);
        getToken();
    }

    /**
     * 获取token并设置请求头
     */
    public void getToken() {
        Map<String, Object> tokenMap = new HashMap<>();
        tokenMap.put("client_id", clientId);
        tokenMap.put("client_secret", clientSecret);
        tokenMap.put("grant_type", "password");
        tokenMap.put("username", username);
        tokenMap.put("password", encryptedText);
        tokenMap.put("public_key", publicKey);
        String tokenMapStr = JSONObject.toJSONString(tokenMap);
        String url = host + MessageFormat.format(tokenURI, version);
        log.info("接口:{},参数:{}", url, tokenMapStr);
        String tokenResult = HttpUtil.post(url, tokenMapStr, 2000);
        log.info("接口:{},返回值:{}", url, tokenResult);
        Authorization = "bearer " + JSONPath.read(tokenResult, "$.data.access_token");
        header.put("Authorization", Authorization);
    }

    @Override
    public void sendMessage(DeviceMessage dm) {
        commonDevice.sendMessage(dm);
    }

    @Override
    public boolean processData() {
        parkStateList();
        parkIsOccupyStatus();
        return true;
    }

    /**
     * 查询设备在离线状态
     */
    public void parkStateList() {
        Map<String, List<DeviceMessage>> onlineStatusList = filterMapByKey(deviceParamListMap, ONLINE_STATUS);
        List<String> deviceIdList = new ArrayList<>();
        onlineStatusList.forEach((s, deviceMessages) -> deviceIdList.add(s.split("_")[0]));

        int pageSize = 500;
        String url = host + MessageFormat.format(getOnlineStatusUrl, version);

        for (int i = 0; i < deviceIdList.size(); i += pageSize) {
            int end = Math.min(i + pageSize, deviceIdList.size());
            List<String> subIpList = deviceIdList.subList(i, end);
            JSONObject param = new JSONObject();
            param.put("pageNum", 1);
            param.put("pageSize", 500);
            param.put("categorys", new int[]{35});
            param.put("types", new String[]{"35_7"});
            param.put("deviceIps", subIpList);
            log.info("接口:{},请求参数:{}", url, param);
            String result = HttpRequest.get(url).addHeaders(header).body(param.toJSONString(), "application/json").timeout(5000).execute().body();
            log.info("接口:{},返回值:{}", url, result);
            JSONArray jsonArray = JSONObject.parseObject(result).getJSONObject("data").getJSONArray("pageData");
            for (int j = 0; j < jsonArray.size(); j++) {
                int onlineStatus = jsonArray.getJSONObject(j).getInteger("isOnline");
                String deviceIp = jsonArray.getJSONObject(j).getString("deviceIp");

                List<DeviceMessage> list1 = onlineStatusList.get(deviceIp + ONLINE_STATUS);
                if (!CollectionUtils.isEmpty(list1)) {
                    for (DeviceMessage status : list1) {
                        status.setValue(onlineStatus + "");
                        sendMessage(status);
                        log.info("停车采集发送在线状态数据：{}", JSON.toJSONString(status));
                    }
                }
            }
        }
    }

    public void parkIsOccupyStatus() {
        JSONArray jsonArray = new JSONArray();
        int page = 0;
        int totalPage;
        do {
            page++;
            String url = host + getIsOccupyStatusUrl + "?pageNum=" + page + "&pageSize=500";
            log.info("接口:{}", url);
            String result = HttpRequest.get(url).addHeaders(header).timeout(5000).execute().body();
            log.info("接口:{},返回值:{}", url, result);
            JSONObject data = JSONObject.parseObject(result).getJSONObject("data");
            totalPage = data.getInteger("totalPage");
            jsonArray = data.getJSONArray("pageData");
            if (jsonArray == null) {
                return;
            }
            for (int j = 0; j < jsonArray.size(); j++) {
                int carportStatus = jsonArray.getJSONObject(j).getInteger("carportStatus");
                String deviceCode = jsonArray.getJSONObject(j).getString("carportCode");
                List<DeviceMessage> list = deviceParamListMap.get(deviceCode + ISOCCUPY_STATUS);
                if (!CollectionUtils.isEmpty(list)) {
                    for (DeviceMessage status : list) {
                        if (carportStatus == 1) {
                            status.setValue("1");
                        } else if (carportStatus == 2) {
                            status.setValue("0");
                        }
                        sendMessage(status);
                        log.info("停车采集发送是否占用数据：{}", JSON.toJSONString(status));
                    }
                }
            }
        } while (totalPage > page);
    }

    public static Map<String, List<DeviceMessage>> filterMapByKey(Map<String, List<DeviceMessage>> map, String keySubstring) {
        return map.entrySet()
                .stream()
                .filter(entry -> entry.getKey().contains(keySubstring))
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
    }


    /**
     * 控制
     *
     * @param meter
     * @param funcid
     * @param value
     * @param message
     * @throws Exception
     */
    @Override
    public void dispatchCommand(String meter, Integer funcid, String value, String message) throws Exception {
    }

    @Override
    public boolean processData(String... obj) throws Exception {
        return false;
    }

    /**
     * 加密密码
     *
     * @param publicKey
     * @param password
     * @return
     * @throws Exception
     */
    private String baseEncrypt(String publicKey, String password) throws Exception {
        byte[] decoded = Base64.decode(publicKey);
        RSAPublicKey pubKey = (RSAPublicKey) KeyFactory.getInstance("RSA").generatePublic(new X509EncodedKeySpec(decoded));
        // RSA加密
        Cipher cipher = Cipher.getInstance("RSA");
        cipher.init(Cipher.ENCRYPT_MODE, pubKey);
        //**此处Base64编码，开发者可以使用自己的库**
        return Base64.encode(cipher.doFinal(password.getBytes("UTF-8")));
    }

}

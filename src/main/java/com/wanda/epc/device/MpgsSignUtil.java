package com.wanda.epc.device;

import cn.hutool.core.date.DateUtil;
import org.apache.commons.lang3.StringUtils;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;

/**
 * mpgs 签名params生产工具类
 */
public class MpgsSignUtil {

    public static String getUrlSignParams(String key, String version, String secret) {
        String now = DateUtil.format(new Date(), "yyyyMMddHHmmss");
        Map signMap = new HashMap();
        signMap.put("key", key);
        signMap.put("version", version);
        signMap.put("timestamp", now);

        String sign = getSign(signMap, secret);

        // 公共请求参数--用来签名
        StringBuilder params = new StringBuilder();
        params.append("?");
        params.append("key=" + key);
        params.append("&version=" + version);
        params.append("&timestamp=" + now);
        params.append("&sign=" + sign);
        return params.toString();
    }

    public static String getSign(Map<String, Object> signMap, String secret) {
        Set<String> keys = signMap.keySet();
        StringBuilder signStr = new StringBuilder();
        TreeSet<String> sortSet = sortSet(keys);
        for (String key : sortSet) {
            if (!StringUtils.isEmpty(signMap.get(key).toString())) {
                signStr.append(key).append("=").append(signMap.get(key)).append("&");
            }
        }
        signStr.append("secret=").append(secret);

        String signValue = createMD5Str(signStr.toString());
        return signValue.toUpperCase();
    }

    private static TreeSet<String> sortSet(Set<String> set) {
        return new TreeSet<>(set);
    }

    public static String createMD5Str(String str) {
        if (StringUtils.isEmpty(str)) {
            return str;
        }

        MessageDigest md5 = null;
        try {
            md5 = MessageDigest.getInstance("MD5");
        } catch (NoSuchAlgorithmException e) {
            e.printStackTrace();
        }
        return parseByteToHex(md5.digest(str.getBytes()));
    }

    public static String parseByteToHex(byte[] content) {
        if (content == null || content.length <= 0) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (byte b : content) {
            String hex = Integer.toHexString(b & 0xFF);
            hex = hex.length() == 1 ? '0' + hex : hex;
            sb.append(hex.toUpperCase());
        }

        return sb.toString();
    }
}

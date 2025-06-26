package com.wanda.epc.util;

import com.alibaba.fastjson.JSONObject;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

import java.util.concurrent.TimeUnit;

/**
 * http请求
 *
 * @author abao
 * @since 2024/6/13
 */
public class OkHttpClientUtil {

    static OkHttpClient.Builder builder = new OkHttpClient.Builder();
    static OkHttpClient httpClient;

    static {
        builder.connectTimeout(5, TimeUnit.SECONDS);
        builder.readTimeout(5, TimeUnit.SECONDS);
        httpClient = builder.build();
    }

    /**
     * post 请求
     *
     * @param requestBody 请求参数
     * @param url          请求路径
     * @return
     * @throws Exception
     */
    public static JSONObject httpPost(JSONObject requestBody, String url) throws Exception {
        RequestBody res = RequestBody.create(okhttp3.MediaType.parse("application/json;charset=UTF-8"), requestBody.toJSONString());
        // 创建 POST 请求
        Request request = new Request.Builder()
                .url(url)
                .post(res)
                .build();
        // 执行 POST 请求并接收响应
        Response response = httpClient.newCall(request).execute();
        //转换成jsonObject
        JSONObject jsonObject = JSONObject.parseObject(response.body().string());
        //关闭连接
        response.close();
        return jsonObject;
    }


    /**
     * get 请求
     *
     * @param url 请求路径
     * @return
     * @throws Exception
     */
    public static JSONObject httpGet(String url) throws Exception {
        // 创建 get 请求
        Request request = new Request.Builder()
                .url(url)
                .build();
        // 执行 get 请求并接收响应
        Response response = httpClient.newCall(request).execute();
        //转换成jsonObject
        JSONObject jsonObject = JSONObject.parseObject(response.body().string());
        //关闭连接
        response.close();
        return jsonObject;
    }
}

package com.ding.utils;

import com.ding.enums.ResponseCodeEnum;
import com.ding.exception.BusinessException;
import io.netty.channel.ConnectTimeoutException;
import okhttp3.*;
import okhttp3.internal.http.RequestException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.ConnectException;
import java.net.SocketException;
import java.net.SocketTimeoutException;
import java.util.Map;
import java.util.concurrent.TimeUnit;


/**
 * @author 丁颖
 * @version 1.0
 * @date:2024/09/13
 */
public class OKHttUtils {
    private static final int TIME_OUT_SECONDS = 8;
    private static final Logger logger = LoggerFactory.getLogger(OKHttUtils.class);
    /*
    OkHttpClient
    * 高效性
        它被设计为高效地处理大量并发请求，使用连接池来复用连接，减少建立新连接的开销。
        支持异步请求，允许在不阻塞主线程的情况下执行网络操作，提高应用的响应性。
     可配置性
        可以通过OkHttpClient.Builder进行各种配置，如设置超时时间、添加拦截器、配置代理等。
        例如，可以设置连接超时和读取超时时间，以确保在一定时间内没有响应时放弃请求。
     拦截器支持
        允许添加拦截器来修改请求和响应。拦截器可以用于实现日志记录、身份验证、缓存等功能。
        可以添加多个拦截器，它们按照添加的顺序依次执行，形成一个请求处理链。
     支持多种协议
        不仅支持 HTTP/1.1 和 HTTP/2，还可以通过配置支持 SPDY 等协议。
        这使得它能够适应不同的网络环境和服务器要求。
    * */
    /*
    * 逐步构建复杂对象
        允许你以逐步的方式构建一个复杂对象，而不是通过一个复杂的构造函数一次性初始化所有属性。例如，使用OkHttpClient.Builder可以分别设置连接超时时间、读取超时时间、添加拦截器等属性，而不是在一个庞大的构造函数中传入所有这些参数。
        这种方式使得代码更加清晰易读，并且可以根据不同的需求灵活地构建对象。
      提高代码的可维护性
        当需要修改对象的创建方式时，只需要在构建器类中进行修改，而不会影响到使用该对象的其他部分代码。例如，如果需要调整OkHttpClient的默认超时时间，只需要在构建器的相关方法中进行修改，而不需要在所有创建OkHttpClient的地方进行改动。
      支持不可变对象
        可以通过构建器创建不可变对象。一旦对象被构建完成，其属性就不能再被修改，这有助于提高代码的安全性和可预测性
    * */
    public static OkHttpClient.Builder getClientBuilder() {
        /*
        *禁用重定向和自动重试连接失败
            通过设置.followRedirects(false)禁用了客户端自动跟随重定向的功能。这意味着如果服务器返回重定向响应，客户端不会自动执行重定向操作。
            .retryOnConnectionFailure(false)禁用了在连接失败时自动重试的功能。这样可以避免在某些情况下不必要的重复连接尝试。
        * */
        OkHttpClient.Builder clientBuilder = new OkHttpClient.Builder().followRedirects(false).retryOnConnectionFailure(false);
        /*
        * 设置连接超时和读取超时时间
            .connectTimeout(TIME_OUT_SECONDS, TimeUnit.SECONDS)设置了连接超时时间为指定的TIME_OUT_SECONDS秒。
            * 如果在这个时间内无法建立连接，将抛出超时异常。
            .readTimeout(TIME_OUT_SECONDS, TimeUnit.SECONDS)设置了读取超时时间为相同的TIME_OUT_SECONDS秒。
            * 如果在这个时间内无法从服务器读取到数据，也将抛出超时异常。
        * */
        clientBuilder.connectTimeout(TIME_OUT_SECONDS, TimeUnit.SECONDS).readTimeout(TIME_OUT_SECONDS, TimeUnit.SECONDS);
        return clientBuilder;
    }

    public static Request.Builder getRequestBuilder(Map<String,String> header) {
        Request.Builder requestBuilder = new Request.Builder();
        if (null !=header){
            for(Map.Entry<String,String> map : header.entrySet()){
                String key = map.getKey();
                String value;
                if (map.getValue()==null){
                    value ="";
                }else {
                    value = map.getValue();
                }
                requestBuilder.addHeader(key,value);
            }
        }
        return requestBuilder;
    }
    public static String getRequest(String url) throws BusinessException {
        ResponseBody responseBody = null;
        try {
            OkHttpClient.Builder clientBuilder = getClientBuilder();
            Request.Builder requestBuilder = getRequestBuilder(null);
            OkHttpClient client = clientBuilder.build();
            Request request = requestBuilder.url(url).build();
            Response response = client.newCall(request).execute();
            responseBody = response.body();
            String responseStr = responseBody.string();
            logger.info("postRequest请求地址:{},返回信息:{}", url, responseStr);
            return responseStr;
        } catch (SocketTimeoutException | ConnectException e) {
            logger.error("Okhttp POST 请求超时,url:{}", url, e);
            throw new BusinessException(ResponseCodeEnum.CODE_500);
        } catch (Exception e) {
            logger.error("Okhttp GET 请求异常，e");
            return null;
        } finally {
            if (responseBody != null) {
                responseBody.close();
            }
        }
    }
}

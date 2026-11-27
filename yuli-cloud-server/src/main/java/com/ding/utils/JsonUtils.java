package com.ding.utils;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

/**
 * @author 丁颖
 * @version 1.0
 * @date:2024/09/13
 */
/*
* json的简单封装
* */
public class JsonUtils {
    private  static final Logger logger = LoggerFactory.getLogger(JsonUtils.class);
    public static String convertObj2Json(Object obj){
        return JSON.toJSONString(obj);
    }
    public static <T>T convertJson2Obj(String json, Class<T> clazz){
        return JSONObject.parseObject(json,clazz);
    }
    public static <T> List<T> convertJsonaArray2List(String json, Class<T> clazz){
        return JSON.parseArray(json,clazz);
    }

    public static void main(String[] args) {

    }
}

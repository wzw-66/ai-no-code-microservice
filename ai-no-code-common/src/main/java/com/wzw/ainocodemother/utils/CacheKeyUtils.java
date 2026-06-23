package com.wzw.ainocodemother.utils;


import cn.hutool.crypto.digest.DigestUtil;
import cn.hutool.json.JSONUtil;

/**
 * 缓存 key 生成工具类
 */
public class CacheKeyUtils {

    /**
     * 根据对象生成缓存key （JSON + MD5）
     * @param object
     * @return
     */
    public static String generateKey(Object object){
        if(object == null){
            return DigestUtil.md5Hex("null");
        }
        //转换成json，再转MD5
        String jsonStr = JSONUtil.toJsonStr(object);
        return DigestUtil.md5Hex(jsonStr);

    }

}

package com.wzw.ainocodemother.utils;

import org.springframework.util.DigestUtils;

import java.nio.charset.StandardCharsets;

public class StringUtils {

    /**
     * 密码加密
     * @param userPassword 密码
     * @return 加密后的密码
     */
    public static String getEncryptPassword(String userPassword){
        //盐值加密
        final String SALT = "wzw";
        return DigestUtils.md5DigestAsHex((SALT + userPassword).getBytes(StandardCharsets.UTF_8));
    }

}

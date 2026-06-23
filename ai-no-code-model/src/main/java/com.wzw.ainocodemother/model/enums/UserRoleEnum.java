package com.wzw.ainocodemother.model.enums;

import cn.hutool.core.util.ObjUtil;
import cn.hutool.core.util.StrUtil;
import lombok.Getter;

public enum UserRoleEnum {

    USER("用户","user"),
    ADMIN("管理员","admin");

    private final String text;

    private final String value;

    UserRoleEnum(String text,String value){
        this.text = text;
        this.value = value;
    }

    public static UserRoleEnum getEnumByValue(String value){
        if (ObjUtil.isEmpty(value)){
            return null;
        }
        System.out.println("传入的value: '" + value + "' 长度: " + (value != null ? value.length() : "null"));
        for(UserRoleEnum anEnum:UserRoleEnum.values()){
            String enumValue = anEnum.getValue();
            if (value.equals(enumValue)){
                System.out.println("找到匹配项: " + anEnum);
                return anEnum;
            }
        }
        return null;
    }

    public String getText() {
        return text;
    }

    public String getValue() {
        return value;
    }
}

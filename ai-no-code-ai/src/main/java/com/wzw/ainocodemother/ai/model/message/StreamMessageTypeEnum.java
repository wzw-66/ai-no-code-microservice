package com.wzw.ainocodemother.ai.model.message;

import lombok.Getter;

@Getter
public enum StreamMessageTypeEnum {

    AI_RESPONSE("ai_response", "AI响应"),
    TOOL_REQUEST("tool_request", "工具请求"),
    TOOL_EXECUTED("tool_execute", "工具执行");

    private final String value;
    private final String text;

    StreamMessageTypeEnum(String value, String text) {
        this.value = value;
        this.text = text;
    }

    /**
     * 根据值获取枚举
     * @param value
     * @return
     */
    public static StreamMessageTypeEnum getEnumByValue(String value) {
        for (StreamMessageTypeEnum streamMessageTypeEnum : values()) {
            if (streamMessageTypeEnum.getValue().equals(value)) {
                return streamMessageTypeEnum;
            }
        }
        return null;
    }


}

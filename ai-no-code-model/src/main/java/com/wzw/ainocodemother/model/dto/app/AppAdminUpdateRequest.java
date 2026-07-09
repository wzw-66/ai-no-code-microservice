package com.wzw.ainocodemother.model.dto.app;

import lombok.Data;

import java.io.Serializable;

/**
 * 滚利元更新应用请求
 */
@Data
public class AppAdminUpdateRequest implements Serializable {

    /**
     * id
     */
    private Long id;

    /**
     * 应用名称
     */
    private String appName;
    /**
     * 应用封面
     */
    private String cover;
    /**
     * 优先级
     */
    private Integer priority;

    private static final long serialVersionUID = 1L;



}

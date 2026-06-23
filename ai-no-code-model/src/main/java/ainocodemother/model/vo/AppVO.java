package com.wzw.ainocodemother.model.vo;

import lombok.Data;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 应用封装类
 *
 * @author wzw
 */
@Data
public class AppVO implements Serializable {
    /**
     * 应用id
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
     * 初始化提示词
     */
    private String initPrompt;
    /**
     * 代码生成类型
     */
    private String codeGenType;
    /**
     * 部署密钥
     */
    private String deployKey;
    /**
     * 部署时间
     */
    private LocalDateTime deployedTime;
    /**
     * 应用优先级
     */
    private Integer priority;
     /**
      * 用户id
      */
    private Long userId;
     /**
      * 创建时间
      */
    private LocalDateTime createTime;
     /**
      * 更新时间
      */
    private LocalDateTime updateTime;

    /**
     * 用户脱敏信息
     */
    private UserVO userVO;
    
    private static final long serialVersionUID = 1L;
}

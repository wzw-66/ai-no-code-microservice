package com.wzw.ainocodemother.ai.tools;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * 工具管理类
 * 统一管理所有工具，提供根据名称获取工具的功能
 */
@Component
@Slf4j
public class ToolManager {

    /**
     * 工具名称到工具实例的映射
     */
    private final Map<String,BaseTool> toolMap = new HashMap<>();

    @Resource
    private BaseTool[] tools;

    @PostConstruct
    public void initTools(){
        for (BaseTool tool : tools) {
            toolMap.put(tool.getToolName(), tool);
            log.info("注册工具：{} -> {}", tool.getToolName(), tool.getDisplayName());
        }
        log.info("工具管理器初始化完成，共注册 {} 个工具",toolMap.size());
    }

    /**
     * 根据工具名称获取工具实例
     * @param toolName 工具名称
     * @return 工具实例
     */
    public BaseTool getTool(String toolName){
        return toolMap.get(toolName);
    }

    /**
     * 获取所有注册的工具实例
     * @return 所有工具实例数组
     */
    public BaseTool[] getAllTools(){
        return tools;
    }


}

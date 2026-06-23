package com.wzw.ainocodemother.service;

import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.core.service.IService;
import com.wzw.ainocodemother.model.dto.chatHistory.ChatHistoryQueryRequest;
import com.wzw.ainocodemother.model.entity.ChatHistory;
import com.wzw.ainocodemother.model.entity.User;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;

import java.time.LocalDateTime;

/**
 * 对话历史 服务层。
 *
 * @author wzw
 */
public interface ChatHistoryService extends IService<ChatHistory> {


    /**
     * 添加消息记录
     * @param appId
     * @param messagee
     * @param messageType
     * @param userId
     * @return
     */
    boolean addChatMessage(Long appId,String messagee,String messageType,Long userId);

    /**
     * 根据应用id删除消息记录
     * @param appId
     * @return
     */
    boolean deleteByAppId(Long appId);

     /**
     * 获取查询条件
     * @param chatHistoryQueryRequest
     * @return
     */
    public QueryWrapper getQueryWrapper(ChatHistoryQueryRequest chatHistoryQueryRequest) ;

    /**
     * 根据应用id和创建时间分页查询对话历史
     * @param appId
     * @param pageSize
     * @param lastCreateTime
     * @param loginUser
     * @return
     */
    public Page<ChatHistory> listAppChatHistoryByPage(Long appId, int pageSize,
                                                      LocalDateTime lastCreateTime,
                                                      User loginUser);

    /**
     * 加载应用的最近对话历史到内存
     * @param appId
     * @param chatMemory
     * @param maxCount 最大加载条数
     * @return 加载成功的条数
     */
    int loadChatHistoryToMemory(Long appId, MessageWindowChatMemory chatMemory, int maxCount);
}

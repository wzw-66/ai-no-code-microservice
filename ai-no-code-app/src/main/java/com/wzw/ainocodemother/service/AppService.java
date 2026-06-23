package com.wzw.ainocodemother.service;

import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.core.service.IService;
import com.wzw.ainocodemother.model.dto.app.AppAddRequest;
import com.wzw.ainocodemother.model.dto.app.AppQueryRequest;
import com.wzw.ainocodemother.model.entity.App;
import com.wzw.ainocodemother.model.entity.User;
import com.wzw.ainocodemother.model.vo.AppVO;
import reactor.core.publisher.Flux;

import java.util.List;

/**
 * 应用 服务层。
 *
 * @author wzw
 */
public interface AppService extends IService<App> {

    /**
     * 获取查询条件
     *
     * @param appQueryRequest
     * @return
     */
    QueryWrapper getQueryWrapper(AppQueryRequest appQueryRequest);

    /**
     * 获取应用封装
     *
     * @param app
     * @return
     */
    AppVO getAppVO(App app);

    /**
     * 分页获取应用封装
     *
     * @param appPage
     * @return
     */
    Page<AppVO> getAppVOPage(Page<App> appPage);

    /**
     * 获取应用封装列表
     * @param appList
     * @return
     */
    List<AppVO> getAppVOList(List<App> appList);

    /**
     * 应用与 AI 对话，生成代码
     * @param appId
     * @param message
     * @param loginUser
     * @return
     */
    Flux<String> chatToGenCode(Long appId, String message, User loginUser);


    void generatorAppScreenshotAsync(Long appId, String codeGenType);

    /**
     * 应用部署
     * @param appId
     * @param loginUser
     * @return 可返回的部署地址
     */
    String deployApp(Long appId,User loginUser);


    /**
     * 创建应用
     * @param appAddRequest
     * @param loginUser
     * @return
     */
    Long createApp(AppAddRequest appAddRequest, User loginUser);
}

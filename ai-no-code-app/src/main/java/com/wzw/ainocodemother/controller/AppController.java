package com.wzw.ainocodemother.controller;


import cn.hutool.core.bean.BeanUtil;
import cn.hutool.json.JSONUtil;
import com.mybatisflex.core.paginate.Page;
import com.wzw.ainocodemother.service.AppService;
import com.wzw.ainocodemother.service.ProjectDownloadService;
import com.wzw.ainocodemother.annotation.AuthCheck;
import com.wzw.ainocodemother.common.BaseResponse;
import com.wzw.ainocodemother.common.DeleteRequest;
import com.wzw.ainocodemother.common.ResultUtils;
import com.wzw.ainocodemother.constant.AppConstant;
import com.wzw.ainocodemother.constant.UserConstant;
import com.wzw.ainocodemother.exception.BusinessException;
import com.wzw.ainocodemother.exception.ErrorCode;
import com.wzw.ainocodemother.exception.ThrowUtils;
import com.wzw.ainocodemother.innerservice.InnerUserService;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.dubbo.config.annotation.DubboReference;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.context.annotation.Lazy;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.io.File;
import java.time.LocalDateTime;
import java.util.Map;

/**
 * 应用接口
 *
 * @author wzw
 */
@RestController
@RequestMapping("/app")
public class AppController {

    @Resource
    private AppService appService;

    @DubboReference
    private InnerUserService userService;

    @Resource
    private ProjectDownloadService projectDownloadService;



    @GetMapping(value = "chat/gen/code",produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<String>> chatToGenCode(@RequestParam Long appId,
                                                       @RequestParam String message,
                                                       HttpServletRequest request) {
        //参数校验
        ThrowUtils.throwIf(appId == null || appId <= 0, ErrorCode.PARAMS_ERROR, "应用 ID 错误");
        ThrowUtils.throwIf(message == null || message.isEmpty(), ErrorCode.PARAMS_ERROR, "消息不能为空");

        //获取当前登录用户
        com.wzw.ainocodemother.model.entity.User loginUser = InnerUserService.getLoginUser(request);
        //嗲用生成代码（SSE 流式返回）
        Flux<String> contentFlux = appService.chatToGenCode(appId, message, loginUser);
        return contentFlux
                .map(chunk -> {
                    Map<String,String> wrapper = Map.of("d",chunk);
                    String jsonData = JSONUtil.toJsonStr(wrapper);
                    return ServerSentEvent.<String>builder()
                            .data(jsonData)
                            .build();
                })
                .concatWith(Mono.just(
                        ServerSentEvent.<String>builder()
                                .event("done")
                                .data("")
                                .build()
                ));
    }




    // region 用户接口

    /**
     * 创建应用
     *
     * @param appAddRequest
     * @param request
     * @return
     */
    /**
     * 创建应用
     *
     * @param appAddRequest 创建应用请求
     * @param request       请求
     * @return 应用 id
     */
    @PostMapping("/add")
    public BaseResponse<Long> addApp(@RequestBody com.wzw.ainocodemother.model.dto.app.AppAddRequest appAddRequest, HttpServletRequest request) {
        ThrowUtils.throwIf(appAddRequest == null, ErrorCode.PARAMS_ERROR);
        // 获取当前用户
        com.wzw.ainocodemother.model.entity.User loginUser = InnerUserService.getLoginUser(request);
        Long appId = appService.createApp(appAddRequest, loginUser);
        return ResultUtils.success(appId);
    }


    /**
     * 删除应用（仅本人）
     *
     * @param deleteRequest
     * @param request
     * @return
     */
    @PostMapping("/delete")
    public BaseResponse<Boolean> deleteApp(@RequestBody DeleteRequest deleteRequest, HttpServletRequest request) {
        if (deleteRequest == null || deleteRequest.getId() <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        com.wzw.ainocodemother.model.entity.User user = InnerUserService.getLoginUser(request);
        long id = deleteRequest.getId();
        // 判断是否存在
        com.wzw.ainocodemother.model.entity.App oldApp = appService.getById(id);
        ThrowUtils.throwIf(oldApp == null, ErrorCode.NOT_FOUND_ERROR);
        // 仅本人或管理员可删除
        if (!oldApp.getUserId().equals(user.getId()) && !userService.isAdmin(user)) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
        }
        boolean b = appService.removeById(id);
        return ResultUtils.success(b);
    }

    /**
     * 更新应用（仅本人，只支持修改名称）
     *
     * @param appUpdateRequest
     * @param request
     * @return
     */
    @PostMapping("/update")
    public BaseResponse<Boolean> updateApp(@RequestBody com.wzw.ainocodemother.model.dto.app.AppUpdateRequest appUpdateRequest, HttpServletRequest request) {
        if (appUpdateRequest == null || appUpdateRequest.getId() <= 0 || appUpdateRequest.getAppName() == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        com.wzw.ainocodemother.model.entity.App app = new com.wzw.ainocodemother.model.entity.App();
        BeanUtil.copyProperties(appUpdateRequest, app);
        // 只能修改名称
        // 参数校验
        String appName = app.getAppName();
        ThrowUtils.throwIf(appName == null || appName.length() > 80, ErrorCode.PARAMS_ERROR, "应用名称过长");
        
        com.wzw.ainocodemother.model.entity.User user = InnerUserService.getLoginUser(request);
        long id = appUpdateRequest.getId();
        // 判断是否存在
        com.wzw.ainocodemother.model.entity.App oldApp = appService.getById(id);
        ThrowUtils.throwIf(oldApp == null, ErrorCode.NOT_FOUND_ERROR);
        // 仅本人可编辑
        if (!oldApp.getUserId().equals(user.getId())) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
        }
        
        // 只更新名称
        com.wzw.ainocodemother.model.entity.App updateApp = new com.wzw.ainocodemother.model.entity.App();
        updateApp.setId(id);
        updateApp.setAppName(appName);
        //设置编辑时间
        updateApp.setEditTime(LocalDateTime.now());
        // 更新数据库
        boolean result = appService.updateById(updateApp);
        if (!result) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR);
        }
        return ResultUtils.success(result);
    }

    /**
     * 根据 id 获取应用（封装类）
     *
     * @param id
     * @return
     */
    @GetMapping("/get/vo")
    public BaseResponse<com.wzw.ainocodemother.model.vo.AppVO> getAppVOById(long id) {
        if (id <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        com.wzw.ainocodemother.model.entity.App app = appService.getById(id);
        if (app == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR);
        }
        return ResultUtils.success(appService.getAppVO(app));
    }

    /**
     * 分页获取应用列表（仅本人）
     *
     * @param appQueryRequest
     * @param request
     * @return
     */
    @PostMapping("/my/list/page/vo")
    public BaseResponse<Page<com.wzw.ainocodemother.model.vo.AppVO>> listMyAppVOByPage(@RequestBody com.wzw.ainocodemother.model.dto.app.AppQueryRequest appQueryRequest,
                                                                                       HttpServletRequest request) {
        if (appQueryRequest == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        com.wzw.ainocodemother.model.entity.User loginUser = InnerUserService.getLoginUser(request);
        appQueryRequest.setUserId(loginUser.getId());
        long current = appQueryRequest.getPageNum();
        long size = appQueryRequest.getPageSize();
        // 限制爬虫
        ThrowUtils.throwIf(size > 20, ErrorCode.PARAMS_ERROR);
        Page<com.wzw.ainocodemother.model.entity.App> appPage = appService.page(new Page<>(current, size),
                appService.getQueryWrapper(appQueryRequest));
        return ResultUtils.success(appService.getAppVOPage(appPage));
    }

    /**
     * 分页获取应用列表（公开，目前根据名称搜索）
     *
     * @param appQueryRequest
     * @return
     */
    @PostMapping("/list/page/vo")
    public BaseResponse<Page<com.wzw.ainocodemother.model.vo.AppVO>> listAppVOByPage(@RequestBody com.wzw.ainocodemother.model.dto.app.AppQueryRequest appQueryRequest) {
        if (appQueryRequest == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        long current = appQueryRequest.getPageNum();
        long size = appQueryRequest.getPageSize();
        // 限制爬虫
        ThrowUtils.throwIf(size > 20, ErrorCode.PARAMS_ERROR);
        // 只查询公开的或者审核通过的，这里暂时只限制 pageSize
        
        Page<com.wzw.ainocodemother.model.entity.App> appPage = appService.page(new Page<>(current, size),
                appService.getQueryWrapper(appQueryRequest));
        return ResultUtils.success(appService.getAppVOPage(appPage));
    }

    /**
     * 分页获取审核通过的应用列表（精选）
     * @param appQueryRequest
     * @return
     */
    @PostMapping("/good/list/page/vo")
    @Cacheable(value = "good_app_page",
    key = "T(com.wzw.ainocodemother.utils.CacheKeyUtils).generateKey(#appQueryRequest)",
    condition = "#appQueryRequest.pageNum <= 10")
    public BaseResponse<Page<com.wzw.ainocodemother.model.vo.AppVO>> listGoodAppVOByPage(@RequestBody com.wzw.ainocodemother.model.dto.app.AppQueryRequest appQueryRequest) {
        if (appQueryRequest == null) {

            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        long current = appQueryRequest.getPageNum();
        long size = appQueryRequest.getPageSize();
        // 限制爬虫
        ThrowUtils.throwIf(size > 20, ErrorCode.PARAMS_ERROR);
        // 只查询公开的或者审核通过的，这里暂时只限制 pageSize
        appQueryRequest.setPriority(AppConstant.GOOD_APP_PRIORITY);
        Page<com.wzw.ainocodemother.model.entity.App> appPage = appService.page(new Page<>(current, size),
                appService.getQueryWrapper(appQueryRequest));
        return ResultUtils.success(appService.getAppVOPage(appPage));
    }

    // endregion

    // region 管理员接口

    /**
     * 删除应用
     *
     * @param deleteRequest
     * @return
     */
    @PostMapping("/admin/delete")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<Boolean> deleteAppByAdmin(@RequestBody DeleteRequest deleteRequest) {
        if (deleteRequest == null || deleteRequest.getId() <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        // 校验是否存在
        com.wzw.ainocodemother.model.entity.App oldApp = appService.getById(deleteRequest.getId());
        ThrowUtils.throwIf(oldApp == null, ErrorCode.NOT_FOUND_ERROR);
        boolean res = appService.removeById(deleteRequest.getId());
        return ResultUtils.success(res);
    }

    /**
     * 更新应用（管理员，支持名称、封面、优先级）
     *
     * @param appAdminUpdateRequest
     * @return
     */
    @PostMapping("/admin/update")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<Boolean> updateAppByAdmin(@RequestBody com.wzw.ainocodemother.model.dto.app.AppAdminUpdateRequest appAdminUpdateRequest) {
        if (appAdminUpdateRequest == null || appAdminUpdateRequest.getId() == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        com.wzw.ainocodemother.model.entity.App app = new com.wzw.ainocodemother.model.entity.App();

        BeanUtil.copyProperties(appAdminUpdateRequest, app);
        // 参数校验
        String appName = app.getAppName();
        if (appName != null && appName.length() > 80) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "应用名称过长");
        }
        // 校验是否存在
        if (appService.getById(app.getId()) == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR);
        }

        // 仅更新指定字段
        com.wzw.ainocodemother.model.entity.App updateApp = new com.wzw.ainocodemother.model.entity.App();
        updateApp.setId(app.getId());
        updateApp.setAppName(app.getAppName());
        updateApp.setCover(app.getCover());
        updateApp.setPriority(app.getPriority());
        updateApp.setEditTime(LocalDateTime.now());
        boolean result = appService.updateById(updateApp);
        return ResultUtils.success(result);
    }

    /**
     * 分页获取应用列表（管理员）
     *
     * @param appQueryRequest
     * @return
     */
    @PostMapping("/admin/list/page/vo")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<Page<com.wzw.ainocodemother.model.vo.AppVO>> listAppVOByPageByAdmin(@RequestBody com.wzw.ainocodemother.model.dto.app.AppQueryRequest appQueryRequest) {
        if (appQueryRequest == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        long current = appQueryRequest.getPageNum();
        long size = appQueryRequest.getPageSize();
        // 管理员不限制条数，或者限制大一点
        // 需求说 "每页数量不限"，这里就不限制 max size 了，只用 request 传来的 size
        
        Page<com.wzw.ainocodemother.model.entity.App> appPage = appService.page(new Page<>(current, size),
                appService.getQueryWrapper(appQueryRequest));
        return ResultUtils.success(appService.getAppVOPage(appPage));
    }
    
    /**
     * 根据 id 获取应用详情（管理员）
     *
     * @param id
     * @return
     */
    @GetMapping("/admin/get/vo")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<com.wzw.ainocodemother.model.vo.AppVO> getAppVOByIdByAdmin(@RequestParam("id") long id) {
        if (id <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        com.wzw.ainocodemother.model.entity.App app = appService.getById(id);
        if (app == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR);
        }
        return ResultUtils.success(appService.getAppVO(app));
    }

    /**
     * 应用部署
     * @param appDeployRequest
     * @param httpServletRequest
     * @return
     */
    @PostMapping("/deploy")
    public BaseResponse<String> deployApp(@RequestBody com.wzw.ainocodemother.model.dto.app.AppDeployRequest appDeployRequest,
                                          HttpServletRequest httpServletRequest){
        ThrowUtils.throwIf(appDeployRequest == null,ErrorCode.PARAMS_ERROR);

        Long appId = appDeployRequest.getAppId();
        ThrowUtils.throwIf(appId == null || appId <= 0 ,ErrorCode.PARAMS_ERROR,"应用id不存在");
        //获取用户信息
        com.wzw.ainocodemother.model.entity.User loginUser = InnerUserService.getLoginUser(httpServletRequest);
        //调用服务器部署应用
        String deployUrl = appService.deployApp(appId, loginUser);
        return ResultUtils.success(deployUrl);
    }




    /**
     * 下载应用代码
     *
     * @param appId    应用ID
     * @param request  请求
     * @param response 响应
     */
    @GetMapping("/download/{appId}")
    public void downloadAppCode(@PathVariable Long appId,
                                HttpServletRequest request,
                                HttpServletResponse response) {
        // 1. 基础校验
        ThrowUtils.throwIf(appId == null || appId <= 0, ErrorCode.PARAMS_ERROR, "应用ID无效");
        // 2. 查询应用信息
        com.wzw.ainocodemother.model.entity.App app = appService.getById(appId);
        ThrowUtils.throwIf(app == null, ErrorCode.NOT_FOUND_ERROR, "应用不存在");
        // 3. 权限校验：只有应用创建者可以下载代码
        com.wzw.ainocodemother.model.entity.User loginUser = InnerUserService.getLoginUser(request);
        if (!app.getUserId().equals(loginUser.getId())) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "无权限下载该应用代码");
        }
        // 4. 构建应用代码目录路径（生成目录，非部署目录）
        String codeGenType = app.getCodeGenType();
        String sourceDirName = codeGenType + "_" + appId;
        String sourceDirPath = AppConstant.CODE_OUTPUT_ROOT_DIR + File.separator + sourceDirName;
        // 5. 检查代码目录是否存在
        File sourceDir = new File(sourceDirPath);
        ThrowUtils.throwIf(!sourceDir.exists() || !sourceDir.isDirectory(),
                ErrorCode.NOT_FOUND_ERROR, "应用代码不存在，请先生成代码");
        // 6. 生成下载文件名（不建议添加中文内容）
        String downloadFileName = String.valueOf(appId);
        // 7. 调用通用下载服务
        projectDownloadService.downloadProjectAsZip(sourceDirPath, downloadFileName, response);
    }

}

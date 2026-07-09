package com.wzw.ainocodemother.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.wzw.ainocodemother.ai.AiCodeGenTypeRoutingServiceFactory;
import com.wzw.ainocodemother.core.AiCodeGeneratorFacade;
import com.wzw.ainocodemother.core.builder.VueProjectBuilder;
import com.wzw.ainocodemother.core.handler.StreamHandlerExecutor;
import com.wzw.ainocodemother.mapper.AppMapper;
import com.wzw.ainocodemother.service.AppService;
import com.wzw.ainocodemother.service.ChatHistoryService;
import com.wzw.ainocodemother.ai.AiCodeGenTypeRoutingService;
import com.wzw.ainocodemother.constant.AppConstant;

import com.wzw.ainocodemother.exception.BusinessException;
import com.wzw.ainocodemother.exception.ErrorCode;
import com.wzw.ainocodemother.exception.ThrowUtils;

import com.wzw.ainocodemother.innerservice.InnerScreenshotService;
import com.wzw.ainocodemother.innerservice.InnerUserService;
import com.wzw.ainocodemother.model.dto.app.AppAddRequest;
import com.wzw.ainocodemother.model.dto.app.AppQueryRequest;
import com.wzw.ainocodemother.model.entity.App;
import com.wzw.ainocodemother.model.entity.User;
import com.wzw.ainocodemother.model.enums.ChatHistoryMessageTypeEnum;
import com.wzw.ainocodemother.model.enums.CodeGenTypeEnum;
import com.wzw.ainocodemother.model.vo.AppVO;
import com.wzw.ainocodemother.model.vo.UserVO;

import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.config.annotation.DubboReference;
import org.apache.dubbo.config.annotation.DubboService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Sinks;

import java.io.File;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 应用 服务层实现。
 *
 * @author wzw
 */
@Service
@Slf4j
public class AppServiceImpl extends ServiceImpl<AppMapper, App> implements AppService {

    @DubboReference
    InnerUserService userService;

    @Resource
    ChatHistoryService chatHistoryService;

    @Resource
    private AiCodeGeneratorFacade aiCodeGeneratorFacade;

    @Resource
    private StreamHandlerExecutor streamHandlerExecutor;

    @Resource
    private VueProjectBuilder vueProjectBuilder;

    @DubboReference
    InnerScreenshotService screenshotService;

    @Resource
    AiCodeGenTypeRoutingServiceFactory aiCodeGenTypeRoutingServiceFactory;

    @Override
    public QueryWrapper getQueryWrapper(AppQueryRequest appQueryRequest) {
        if (appQueryRequest == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "查询参数为空");
        }

        Long id = appQueryRequest.getId();
        String appName = appQueryRequest.getAppName();
        String cover = appQueryRequest.getCover();
        Integer priority = appQueryRequest.getPriority();
        Long userId = appQueryRequest.getUserId();
        String sortField = appQueryRequest.getSortField();
        String sortOrder = appQueryRequest.getSortOrder();
        String initPrompt = appQueryRequest.getInitPrompt();
        String deployKey = appQueryRequest.getDeployKey();
        String codeGenType = appQueryRequest.getCodeGenType();
        // 初始化提示词
        QueryWrapper queryWrapper = QueryWrapper.create();
        queryWrapper.eq("id", id);
        queryWrapper.eq("priority", priority);
        queryWrapper.eq("codeGenType", codeGenType);
        queryWrapper.eq("deployKey", deployKey);
        queryWrapper.eq("userId", userId);
        queryWrapper.like("appName", appName);
        queryWrapper.like("cover", cover);
        queryWrapper.like("initPrompt", initPrompt);
        queryWrapper.orderBy(sortField, "ascend".equals(sortOrder));
        return queryWrapper;
    }

    /**
     * 将单个应用转换为应用VO
     *
     * @param app
     * @return
     */
    @Override
    public AppVO getAppVO(App app) {
        if (app == null) {
            return null;
        }
        AppVO appVO = new AppVO();
        BeanUtil.copyProperties(app, appVO);
        // 脱敏用户信息
        Long userId = app.getUserId();
        if (userId != null) {
            User user = userService.getById(userId);
            appVO.setUserVO(userService.getUserVO(user));
        }
        return appVO;
    }

    /**
     * 分页获取应用VO列表
     *
     * @param appPage
     * @return
     */
    @Override
    public Page<AppVO> getAppVOPage(Page<App> appPage) {
        // 获取应用列表
        List<App> appList = appPage.getRecords();
        Page<AppVO> appVOPage = new Page<>(appPage.getPageNumber(), appPage.getPageSize(), appPage.getTotalRow());
        if (CollUtil.isEmpty(appList)) {
            return appVOPage;
        }
        List<AppVO> appVOList = getAppVOList(appList);
        appVOPage.setRecords(appVOList);
        return appVOPage;
    }

    /**
     * 将应用列表转换为应用VO列表
     *
     * @param appList
     * @return
     */
    @Override
    public List<AppVO> getAppVOList(List<App> appList) {
        if (CollUtil.isEmpty(appList)) {
            return new ArrayList<>();
        }
        // 批量获取用户信息
        Set<Long> userIdSet = appList.stream().map(App::getUserId).collect(Collectors.toSet());
        List<User> userList = userService.listByIds(userIdSet);
        // 转换为用户VO列表
        Map<Long, UserVO> userVOMap = userList.stream().collect(Collectors.toMap(User::getId, userService::getUserVO));
        // 转换为应用VO列表
        List<AppVO> appVOList = appList.stream().map(app -> {
            AppVO appVO = getAppVO(app);
            appVO.setUserVO(userVOMap.get(app.getUserId()));
            return appVO;
        }).collect(Collectors.toList());
        return appVOList;
    }

    @Override
    public Flux<String> chatToGenCode(Long appId, String message, User loginUser) {
        // 1.参数校验
        if (appId == null || appId <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "应用 ID 错误");
        }
        if (StrUtil.isBlank(message)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "消息不能为空");
        }

        // 2.查询应用信息
        App app = this.getById(appId);
        if (app == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "应用不存在");
        }
        // 3.权限校验，仅本人可以和自己的应用对话
        if (!app.getUserId().equals(loginUser.getId())) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "无权限访问");
        }
        // 4.获取生成模式
        String codeGenType = app.getCodeGenType();
        if (StrUtil.isBlank(codeGenType)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "生成模式不能为空");
        }
        CodeGenTypeEnum codeGenTypeEnum = CodeGenTypeEnum.getEnumByValue(codeGenType);
        if (codeGenTypeEnum == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "生成模式不存在");
        }
        // 5.调用ai前，保存用户消息到数据库中
        chatHistoryService.addChatMessage(appId, message, ChatHistoryMessageTypeEnum.USER.getValue(), loginUser.getId());



        // 6.调用 AI 生成代码
        Flux<String> codeFlux = aiCodeGeneratorFacade.generateAndSaveCodeStream(message, codeGenTypeEnum, appId);


        // 用于在异步构建时推送状态消息
        Sinks.Many<String> buildStatusSink = Sinks.many().unicast().onBackpressureBuffer();

        // 7.调用ai后，保存ai回复消息到数据库中
        Flux<String> messageFlux = streamHandlerExecutor.doExecute(codeFlux, chatHistoryService, appId, loginUser, codeGenTypeEnum);

        // 合并构建状态消息流
        Flux<String> combinedFlux = Flux.merge(messageFlux, buildStatusSink.asFlux());

        //返回的最后截图，并上传给cos
        return combinedFlux.doOnComplete(
                () -> {
                    // 8.生成应用截图并上传到cos
                    if (CodeGenTypeEnum.VUE_PROJECT.equals(codeGenTypeEnum)) {
                        String projectPath = AppConstant.CODE_OUTPUT_ROOT_DIR + File.separator + codeGenType + "_" + appId;
                        log.info("开始构建 Vue 项目: {}", projectPath);
                        //构建Vue项目，然后再进行截图，传入 sink 推送进度
                        vueProjectBuilder.buildProjectAsync(projectPath).thenRun(() -> {
                            generatorAppScreenshotAsync(appId, codeGenType);
                        });
                    } else {
                        generatorAppScreenshotAsync(appId, codeGenType);
                        // 非 Vue 项目直接完成 sink
                        buildStatusSink.tryEmitComplete();
                    }
                }
        );
    }

    /**
     * 异步生成应用截图并上传到cos
     *
     * @param appId
     * @param codeGenType
     */
    @Override
    public void generatorAppScreenshotAsync(Long appId, String codeGenType) {
        //使用虚拟线程执行异步任务
        Thread.startVirtualThread(() -> {
            String projectPath = getAppProjectPath(appId, codeGenType);
            // 生成并上传截图
            String coverUrl = screenshotService.generateAndUploadScreenshot(projectPath);
            // 保存截图到数据库
            App updateApp = new App();
            updateApp.setId(appId);
            updateApp.setCover(coverUrl);
            boolean updated = this.updateById(updateApp);
            ThrowUtils.throwIf(!updated, ErrorCode.OPERATION_ERROR, "更新应用截图失败");
        });
    }

    /**
     * 通过应用ID和代码生成类型获取应用项目路径
     *
     * @param appId
     * @param codeGenType
     * @return
     */
    private String getAppProjectPath(Long appId, String codeGenType) {
        if (CodeGenTypeEnum.VUE_PROJECT.getValue().equals(codeGenType)) {
            return AppConstant.CODE_OUTPUT_ROOT_DIR +
                    File.separator + codeGenType + "_" +
                    appId + File.separator + "dist"
                    + File.separator + "index.html";
        } else if (CodeGenTypeEnum.HTML.getValue().equals(codeGenType)
                || CodeGenTypeEnum.HTML.getValue().equals(codeGenType)) {
            return AppConstant.CODE_OUTPUT_ROOT_DIR +
                    File.separator + codeGenType + "_" +
                    appId + File.separator + "index.html";
        } else {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "生成模式不存在");
        }
    }

    @Override
    public String deployApp(Long appId, User loginUser) {
        // 1.参数校验
        ThrowUtils.throwIf(appId == null || appId <= 0, ErrorCode.PARAMS_ERROR, "应用 ID 错误");
        ThrowUtils.throwIf(loginUser == null, ErrorCode.NOT_LOGIN_ERROR, "用户未登录");

        // 2.查询用户信息
        App app = this.getById(appId);
        ThrowUtils.throwIf(app == null, ErrorCode.NOT_FOUND_ERROR, "应用不存在");

        // 3.权限校验，仅本人可以部署自己的应用
        if (!app.getUserId().equals(loginUser.getId())) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
        }

        // 4.检查是否已有 deployKey
        // 如果没有，则生成 6 位 deployKey（字母 + 数字）
        String deployKey = app.getDeployKey();
        if (StrUtil.isBlank(deployKey)) {
            deployKey = RandomUtil.randomString(6);
            app.setDeployKey(deployKey);
        }

        // 5.获取代码生成类型，获取原始代码生成目录
        String codeGenType = app.getCodeGenType();
        String sourceDirName = codeGenType + "_" + appId;
        String sourceDirPath = AppConstant.CODE_OUTPUT_ROOT_DIR + File.separator + sourceDirName;

        // 6.检查路径是否存在
        File sourceDir = new File(sourceDirPath);
        if (!sourceDir.exists() || !sourceDir.isDirectory()) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "应用代码路径不存在，请先生成应用");
        }

        // 7. Vue项目特殊处理，执行构建
        CodeGenTypeEnum codeGenTypeEnum = CodeGenTypeEnum.getEnumByValue(codeGenType);
        if (CodeGenTypeEnum.VUE_PROJECT.equals(codeGenTypeEnum)) {
            //将dist中的了目录复制
            boolean buildSuccess = vueProjectBuilder.buildProject(sourceDirPath);
            ThrowUtils.throwIf(!buildSuccess, ErrorCode.SYSTEM_ERROR, "Vue 项目构建失败，请重试");
            //检查 dist 目录是否存在
            File distDir = new File(sourceDirPath, "dist");
            ThrowUtils.throwIf(!distDir.exists() || !distDir.isDirectory(), ErrorCode.SYSTEM_ERROR, "Vue 项目构建失败，请重试");
            sourceDir = distDir;
        }


        // 8. 复制文件到部署目录
        String deployDirPath = AppConstant.CODE_DEPLOY_ROOT_DIR + File.separator + deployKey;
        try {
            FileUtil.copyContent(sourceDir, new File(deployDirPath), true);
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "应用部署失败" + e.getMessage());
        }

        // 9.更新数据库
        App updateApp = new App();
        updateApp.setId(app.getId());
        updateApp.setDeployKey(deployKey);
        updateApp.setDeployedTime(LocalDateTime.now());
        boolean updateResult = this.updateById(updateApp);
        ThrowUtils.throwIf(!updateResult, ErrorCode.OPERATION_ERROR, "更新应用部署信息失败");
        // 9.返回可访问的 URL 地址
        return String.format("%s/%s", AppConstant.CODE_DEPLOY_HOST, deployKey);
    }


    @Override
    public boolean removeById(Serializable id) {
        // 1.参数校验
        if (id == null) {
            return false;
        }
        Long appId = Long.valueOf(id.toString());
        if (appId <= 0) {
            return false;
        }
        // 2.删除应用相关的消息记录
        try {
            chatHistoryService.removeById(appId);
        } catch (Exception e) {
            log.error("删除应用相关的消息记录失败，应用 ID：{}", appId, e);
        }
        // 3.删除应用
        boolean removeResult = super.removeById(id);
        ThrowUtils.throwIf(!removeResult, ErrorCode.OPERATION_ERROR, "删除应用失败");
        return removeResult;
    }

    /**
     * 创建应用
     *
     * @param appAddRequest
     * @param loginUser
     * @return
     */
    @Override
    public Long createApp(AppAddRequest appAddRequest, User loginUser) {

        // 参数校验
        String initPrompt = appAddRequest.getInitPrompt();
        ThrowUtils.throwIf(StrUtil.isBlank(initPrompt), ErrorCode.PARAMS_ERROR, "初始化 prompt 不能为空");
        // 获取当前登录用户
        // 构造入库对象
        App app = new App();
        BeanUtil.copyProperties(appAddRequest, app);
        app.setUserId(loginUser.getId());
        // 应用名称暂时为 initPrompt 前 12 位 TODO
        app.setAppName(initPrompt.substring(0, Math.min(initPrompt.length(), 12)));
        // 使用 AI 智能体选择代码生成类型
        AiCodeGenTypeRoutingService aiCodeGenTypeRoutingService = aiCodeGenTypeRoutingServiceFactory.createAiCodeGenTypeRoutingService();
        CodeGenTypeEnum selectedCodeGenTypeEnum = aiCodeGenTypeRoutingService.routeCodeGenType(initPrompt);
        app.setCodeGenType(selectedCodeGenTypeEnum.getValue());
        // 插入数据库
        boolean result = this.save(app);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
        return app.getId();
    }


}

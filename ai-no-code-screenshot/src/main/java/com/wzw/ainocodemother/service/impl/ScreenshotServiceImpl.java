package com.wzw.ainocodemother.service.impl;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.StrUtil;
import com.wzw.ainocodemother.exception.BusinessException;
import com.wzw.ainocodemother.exception.ErrorCode;
import com.wzw.ainocodemother.manager.CosManager;
import com.wzw.ainocodemother.service.ScreenshotService;
import com.wzw.ainocodemother.utils.WebScreenshotUtils;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.File;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

@Service
@Slf4j
public class ScreenshotServiceImpl implements ScreenshotService {

    @Resource
    private CosManager cosManager;

    @Resource
    private WebScreenshotUtils webScreenshotUtils;

    /**
     * 生成并上传网页截图
     * @param webUrl 网址
     * @return
     */
    @Override
    public String generateAndUploadScreenshot(String webUrl) {
        // 参数校验
        if (webUrl == null || webUrl.isEmpty()) {
            log.error("webUrl 不能为空");
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "webUrl 不能为空");
        }
        // 本地截图
        String screenshotPath = webScreenshotUtils.saveWebPageScreenshot(webUrl);
        if (screenshotPath == null || screenshotPath.isEmpty()) {
            log.error("截图路径不能为空");
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "截图路径不能为空");
        }
        // 上传图片到 COS
        try {
            String cosPath = uploadScreenshotToCos(screenshotPath);
            return cosPath;
        } catch (Exception e) {
            log.error("上传截图到COS失败: {}", e.getMessage());
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "上传截图到COS失败");
        }finally {
            boolean isDel = FileUtil.del(screenshotPath);
            if (!isDel) {
                log.error("删除本地截图失败: {}", screenshotPath);
            }
        }

    }

    private String uploadScreenshotToCos(String localScreenshotPath) {
        if (StrUtil.isBlank(localScreenshotPath)) {
            log.error("本地截图路径不能为空");
            return null;
        }
        // 校验文件是否存在
        File screenshotFile = new File(localScreenshotPath);
        if (!screenshotFile.exists()) {
            log.error("本地截图文件不存在: {}", localScreenshotPath);
            return null;
        }
        // 上传到 COS
        String fileName = UUID.randomUUID().toString().substring(0,8) + "_compressed.jpg";
        String key = generateScreenshotKey(fileName);
        String cosPath = cosManager.uploadFile(key, new File(localScreenshotPath));
        if (StrUtil.isBlank(cosPath)) {
            return null;
        }
        return cosPath;
    }

    private String generateScreenshotKey(String fileName){
        String datePath = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy/MM/dd"));
        return datePath + "/" + fileName;
    }

}

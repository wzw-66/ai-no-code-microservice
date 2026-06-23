package com.wzw.ainocodemother.service.impl;

import cn.hutool.core.util.StrUtil;
import cn.hutool.core.util.ZipUtil;
import com.wzw.ainocodemother.service.ProjectDownloadService;
import com.wzw.ainocodemother.exception.BusinessException;
import com.wzw.ainocodemother.exception.ErrorCode;
import com.wzw.ainocodemother.exception.ThrowUtils;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.FileFilter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Set;


@Service
@Slf4j
public class ProjectDownloadServiceImpl implements ProjectDownloadService {


    /**
     * 忽略目录名称
     */
    private static final Set<String> IGNORED_NAMES = Set.of(
            ".git",
            ".idea",
            ".vscode",
            ".DS_Store",
            ".mvn",
            ".env",
            "target",
            "node_modules",
            "dist",
            "build"
    );

    /**
     * 忽略文件扩展名
     */
    private static final Set<String> IGNORED_EXTENSIONS = Set.of(
            ".log",
            ".tmp",
            ".cache"
    );


    @Override
    public void downloadProjectAsZip(String projectPath, String downloadFileName, HttpServletResponse response) {
        // 基础校验
        ThrowUtils.throwIf(StrUtil.isBlank(projectPath), ErrorCode.PARAMS_ERROR, "项目路径不能为空");
        ThrowUtils.throwIf(StrUtil.isBlank(downloadFileName), ErrorCode.PARAMS_ERROR, "下载文件名不能为空");
        File projectDir = new File(projectPath);
        ThrowUtils.throwIf(!projectDir.exists(), ErrorCode.PARAMS_ERROR, "项目路径不存在");
        ThrowUtils.throwIf(!projectDir.isDirectory(), ErrorCode.PARAMS_ERROR, "项目路径不是目录");
        log.info("开始打包下载项目：{} -> {}.zip", projectPath,downloadFileName);
        // 设置 HTTP 响应头
        response.setStatus(HttpServletResponse.SC_OK);
        response.setContentType("application/zip");
        response.setHeader("Content-Disposition", "attachment; filename=\"" + downloadFileName + ".zip\"");
        // 定义文件过滤器
        FileFilter filter = file -> isPathAllowed(projectDir.toPath(), file.toPath());
        // 压缩
        try {
            // 使用 Hutool 压缩目录
            ZipUtil.zip(response.getOutputStream(), StandardCharsets.UTF_8,false, filter,projectDir);
            log.info("打包下载项目成功：{} -> {}.zip", projectPath,downloadFileName);
        } catch (IOException e) {
            log.error("打包下载项目失败：{}", projectPath, e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "打包下载项目失败");
        }
    }

    /**
     * 校验路径是否允许包含在压缩包中
     * @param projectRoot 项目根目录
     * @param fullPath 完整路径
     * @return 是否允许
     */
    private boolean isPathAllowed(Path projectRoot, Path fullPath){
        //获取相对路径
        Path relativePath = projectRoot.relativize(fullPath);
        //检查路径中的每一部分是否符合要求
        for (Path part : relativePath) {
            String partName = part.toString();
            //检查是否为忽略目录
            if (IGNORED_NAMES.contains(partName)) {
                return false;
            }
            //检查是否为忽略文件扩展名
            if (IGNORED_EXTENSIONS.stream().anyMatch(ext -> partName.endsWith(ext))) {
                return false;
            }
        }
        return true;
    }




}

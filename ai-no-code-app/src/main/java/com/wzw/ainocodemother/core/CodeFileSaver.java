package com.wzw.ainocodemother.core;


import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.IdUtil;
import com.wzw.ainocodemother.ai.model.HtmlCodeResult;
import com.wzw.ainocodemother.ai.model.MultiFileCodeResult;
import com.wzw.ainocodemother.constant.AppConstant;
import com.wzw.ainocodemother.model.enums.CodeGenTypeEnum;

import java.io.File;
import java.nio.charset.StandardCharsets;

@Deprecated
public class CodeFileSaver {

    /**
     * 文件保存目录
     */
    private static final String FILE_SAVE_ROOT_DIR = AppConstant.CODE_OUTPUT_ROOT_DIR;


    /**
     * 保存 HTML 网页代码
     * @param htmlCodeResult
     * @return
     */
    public static File saveHtmlCodeResult(HtmlCodeResult htmlCodeResult) {
        // 构建目录路径
        String baseDirPath = buildUniqueDir(CodeGenTypeEnum.HTML.getValue());
        // 写入 HTML 文件
        writeToFIle(baseDirPath, "index.html",htmlCodeResult.getHtmlCode());
        return new File(baseDirPath);
    }


    /**
     * 保存多文件网页代码
     * @param multiFileCodeResult
     * @return
     */
    public static File saveMultiFileCodeResult(MultiFileCodeResult multiFileCodeResult) {
        String baseDirPath = buildUniqueDir(CodeGenTypeEnum.MULTI_FILE.getValue());
        writeToFIle(baseDirPath, "index.html",multiFileCodeResult.getHtmlCode());
        writeToFIle(baseDirPath, "style.css",multiFileCodeResult.getCssCode());
        writeToFIle(baseDirPath, "script.js",multiFileCodeResult.getJsCode());
        return new File(baseDirPath);
    }

    /**
     * 构建文件的唯一路径：tmp/code_output/{bizType}_{snowflakeId}
     * @param bizType
     * @return
     */
    private static String buildUniqueDir(String bizType){
        String dirPath = FILE_SAVE_ROOT_DIR + File.separator + bizType + "_" + IdUtil.getSnowflakeNextIdStr();

        FileUtil.mkdir(dirPath);
        return dirPath;
    }


    /**
     * 保存单个文件
     * @param dirPath
     * @param filename
     * @param content
     */

    private static void writeToFIle(String dirPath,String filename,String content){
        String filePath = dirPath + File.separator + filename;
        FileUtil.writeString(content,filePath, StandardCharsets.UTF_8);
    }
}

package com.wzw.ainocodemother.core.saver;

import cn.hutool.core.util.StrUtil;
import com.wzw.ainocodemother.ai.model.MultiFileCodeResult;
import com.wzw.ainocodemother.exception.BusinessException;
import com.wzw.ainocodemother.exception.ErrorCode;
import com.wzw.ainocodemother.model.enums.CodeGenTypeEnum;

public class MultiFileFileSaverTemplate extends CodeFileSaverTemplate<MultiFileCodeResult>{
    /**
       * 获取代码生成类型
     */
    @Override
    protected CodeGenTypeEnum getCodeType() {
        return CodeGenTypeEnum.MULTI_FILE;
    }

    /**
     * 保存多个文件
     * @param result
     * @param baseDirPath
     */
    @Override
    protected void saveFiles(MultiFileCodeResult result, String baseDirPath) {
        //保存HTML代码
        writeToFIle(baseDirPath, "index.html", result.getHtmlCode());
        //保存CSS代码
        writeToFIle(baseDirPath, "style.css", result.getCssCode());
        //保存JS代码
        writeToFIle(baseDirPath, "script.js", result.getJsCode());
    }

    /**
     * 验证参数
     * @param result
     */
    @Override
    protected void validateInput(MultiFileCodeResult result) {
        super.validateInput(result);
        if (StrUtil.isBlank(result.getHtmlCode())) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR,"HTML代码不能为空");
        }
    }
}

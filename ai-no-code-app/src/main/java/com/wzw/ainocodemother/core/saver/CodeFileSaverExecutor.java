package com.wzw.ainocodemother.core.saver;

import com.wzw.ainocodemother.ai.model.HtmlCodeResult;
import com.wzw.ainocodemother.ai.model.MultiFileCodeResult;
import com.wzw.ainocodemother.exception.BusinessException;
import com.wzw.ainocodemother.exception.ErrorCode;
import com.wzw.ainocodemother.model.enums.CodeGenTypeEnum;

import java.io.File;

public class CodeFileSaverExecutor {

    private static final HtmlCodeFileSaverTemplate htmlCodeFileSaverTemplate = new HtmlCodeFileSaverTemplate();

    private static final MultiFileFileSaverTemplate multiFileFileSaverTemplate = new MultiFileFileSaverTemplate();

    /**
     * 执行代码保存
     * @param result
     * @param codeGenTypeEnum
     * @param appId
     * @return
     */

    public static File executeSaver(Object result, CodeGenTypeEnum codeGenTypeEnum,Long appId) {
        return switch (codeGenTypeEnum) {
            case HTML -> htmlCodeFileSaverTemplate.saveCode((HtmlCodeResult) result,appId);
            case MULTI_FILE -> multiFileFileSaverTemplate.saveCode((MultiFileCodeResult) result,appId);
            default -> throw new BusinessException(ErrorCode.SYSTEM_ERROR,"不支持的代码生成");
        };
    }


}

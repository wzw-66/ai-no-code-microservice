package com.wzw.ainocodemother.ai.model;

import dev.langchain4j.model.output.structured.Description;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * HTML 代码结果
 */
@Description("生成 HTML 代码文件的结果")
@Data
@AllArgsConstructor
@NoArgsConstructor
public class HtmlCodeResult {

    /**
     * HTML 代码
     */
    @Description("HTML 代码")
    private String htmlCode;
    /**
     * 描述
     */
    @Description("生成代码的描述")
    private String description;

}

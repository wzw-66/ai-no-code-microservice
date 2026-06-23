package com.wzw.ainocodemother.ai;

import com.wzw.ainocodemother.model.enums.CodeGenTypeEnum;
import dev.langchain4j.service.SystemMessage;

public interface AiCodeGenTypeRoutingService {


    /**
     * 根据用户需求路由代码生成类型
     * @param codeGenType
     * @return
     */
    @SystemMessage(fromResource = "prompt/codegen-routing-system-prompt.txt")
    CodeGenTypeEnum routeCodeGenType(String codeGenType);


}

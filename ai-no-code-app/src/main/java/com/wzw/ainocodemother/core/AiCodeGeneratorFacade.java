package com.wzw.ainocodemother.core;

import cn.hutool.json.JSONUtil;
import com.wzw.ainocodemother.ai.AiCodeGeneratorServiceFactory;
import com.wzw.ainocodemother.core.parser.CodeParserExecutor;
import com.wzw.ainocodemother.core.saver.CodeFileSaverExecutor;
import com.wzw.ainocodemother.ai.AiCodeGeneratorService;
import com.wzw.ainocodemother.ai.model.HtmlCodeResult;
import com.wzw.ainocodemother.ai.model.MultiFileCodeResult;
import com.wzw.ainocodemother.ai.model.message.AiResponseMessage;
import com.wzw.ainocodemother.ai.model.message.ToolExecutedMessage;
import com.wzw.ainocodemother.ai.model.message.ToolRequestMessage;
import com.wzw.ainocodemother.exception.BusinessException;
import com.wzw.ainocodemother.exception.ErrorCode;
import com.wzw.ainocodemother.model.enums.CodeGenTypeEnum;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.service.TokenStream;
import dev.langchain4j.service.tool.ToolExecution;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.io.File;

/**
 * 代码生成器门面类
 */
@Slf4j
@Service
public class AiCodeGeneratorFacade {

    @Resource
    private AiCodeGeneratorServiceFactory aiCodeGeneratorServiceFactory;


    /**
     * 生成并保存代码（统一入口）
     *
     * @param userMessage
     * @param codeGenTypeEnum
     * @param appId 应用id
     * @return
     */
    public File generateAndSaveCode(String userMessage, CodeGenTypeEnum codeGenTypeEnum,Long appId) {
        if (codeGenTypeEnum == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "生成类型不能为空");
        }
        if (userMessage == null || userMessage.isEmpty()) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "用户消息不能为空");
        }
        // 根据 appId 获取相应的 AI 服务实例
        AiCodeGeneratorService aiCodeGeneratorService = aiCodeGeneratorServiceFactory.getAiCodeGeneratorService(appId,
                codeGenTypeEnum);
        return switch (codeGenTypeEnum) {
            case HTML -> {
                HtmlCodeResult htmlCodeResult = aiCodeGeneratorService.generateHtmlCode(userMessage);
                yield CodeFileSaverExecutor.executeSaver(htmlCodeResult, CodeGenTypeEnum.HTML,appId);
            }
            case MULTI_FILE -> {
                MultiFileCodeResult multiFileCodeResult = aiCodeGeneratorService.generateMultiFileCode(userMessage);
                yield CodeFileSaverExecutor.executeSaver(multiFileCodeResult, CodeGenTypeEnum.MULTI_FILE,appId);
            }
            default ->
                    throw new BusinessException(ErrorCode.SYSTEM_ERROR, "不支持的生成类型" + codeGenTypeEnum.getValue());
        };
    }
    /**
     * 生成并保存代码（统一入口，流式）
     *
     * @param userMessage
     * @param codeGenTypeEnum
     * @param appId 应用id
     * @return
     */
    public Flux<String> generateAndSaveCodeStream(String userMessage, CodeGenTypeEnum codeGenTypeEnum,Long appId) {
        if (codeGenTypeEnum == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "生成类型不能为空");
        }
        if (userMessage == null || userMessage.isEmpty()) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "用户消息不能为空");
        }
        // 根据 appId 获取相应的 AI 服务实例
        AiCodeGeneratorService aiCodeGeneratorService = aiCodeGeneratorServiceFactory.getAiCodeGeneratorService(appId,
                codeGenTypeEnum);
        return switch (codeGenTypeEnum) {
            case HTML -> {
                Flux<String> resultFlux = aiCodeGeneratorService.generateHtmlCodeStream(userMessage);
                // 解析并保存代码
                yield processCodeStream(resultFlux, CodeGenTypeEnum.HTML,appId);
            }
            case MULTI_FILE -> {
                Flux<String> resultFlux = aiCodeGeneratorService.generateMultiFileCodeStream(userMessage);
                // 解析并保存代码
                yield processCodeStream(resultFlux, CodeGenTypeEnum.MULTI_FILE,appId);
            }
            case VUE_PROJECT -> {
                TokenStream tokenStream = aiCodeGeneratorService.generateVueProjectCodeStream(appId,userMessage);
                //将TokenStream类型转换为Flux<String>类型
                yield processTokenStream(tokenStream);
            }
            default ->
                    throw new BusinessException(ErrorCode.SYSTEM_ERROR, "不支持的生成类型" + codeGenTypeEnum.getValue());
        };
    }

    /**
     * 将 TokenStream 转换为 Flux<String>，并传递工具调用信息
     *
     * @param tokenStream TokenStream 对象
     * @return Flux<String> 流式响应
     */
    private Flux<String> processTokenStream(TokenStream tokenStream) {
        return Flux.create(sink -> {
            tokenStream.onPartialResponse((String partialResponse) -> {
                        AiResponseMessage aiResponseMessage = new AiResponseMessage(partialResponse);
                        sink.next(JSONUtil.toJsonStr(aiResponseMessage));
                    })
                    .onPartialToolExecutionRequest((index, toolExecutionRequest) -> {
                        ToolRequestMessage toolRequestMessage = new ToolRequestMessage(toolExecutionRequest);
                        sink.next(JSONUtil.toJsonStr(toolRequestMessage));
                    })
                    .onToolExecuted((ToolExecution toolExecution) -> {
                        ToolExecutedMessage toolExecutedMessage = new ToolExecutedMessage(toolExecution);
                        sink.next(JSONUtil.toJsonStr(toolExecutedMessage));
                    })
                    .onCompleteResponse((ChatResponse response) -> {
                        sink.complete();
                    })
                    .onError((Throwable error) -> {
                        error.printStackTrace();
                        sink.error(error);
                    })
                    .start();
        });
    }


    /**
     * 封装流式处理
     * @param resultFlux
     * @param codeGenTypeEnum
     * @param appId 应用id
     * @return
     */
    private Flux<String> processCodeStream(Flux<String> resultFlux, CodeGenTypeEnum codeGenTypeEnum,Long appId) {
        //定义字符串拼接器
        StringBuilder stringBuilder = new StringBuilder();
        return resultFlux.doOnNext(
                s -> stringBuilder.append(s)
        ).doOnComplete(() -> {
            try {
                String completeCode = stringBuilder.toString();
                //使用执行器解析代码
                Object parsedResult = CodeParserExecutor.executeParser(completeCode, codeGenTypeEnum);
                //使用执行器保存代码
                File file = CodeFileSaverExecutor.executeSaver(parsedResult, codeGenTypeEnum,appId);
                log.info("文件创建成功，目录为：{}", file.getAbsolutePath());
            } catch (Exception e) {
                log.error("保存失败：{}", e.getMessage());
            }
        });
    }


}

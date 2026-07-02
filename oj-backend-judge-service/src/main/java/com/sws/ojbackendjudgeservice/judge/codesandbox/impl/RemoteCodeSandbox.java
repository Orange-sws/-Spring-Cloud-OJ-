package com.sws.ojbackendjudgeservice.judge.codesandbox.impl;

import cn.hutool.http.HttpUtil;
import cn.hutool.json.JSONUtil;
import com.sws.backendmodel.model.codesandbox.ExecuteCodeRequest;
import com.sws.backendmodel.model.codesandbox.ExecuteCodeResponse;
import com.sws.ojbackendjudgeservice.judge.codesandbox.CodeSandbox;
import com.sws.swsbackendcommon.common.ErrorCode;
import com.sws.swsbackendcommon.exception.BusinessException;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;

@Slf4j
public class RemoteCodeSandbox implements CodeSandbox {

    private static final String AUTH_REQUEST_HEADER = "auth";
    private static final String AUTH_HEADER_SECRET = "secretKey";
    private static final String REMOTE_SANDBOX_URL = "http://192.168.119.129:8090/executeCode";

    @Override
    public ExecuteCodeResponse executeCode(ExecuteCodeRequest executeCodeRequest) {
        log.info("========== 远程代码沙箱开始执行 ==========");
        log.info("语言: {}", executeCodeRequest.getLanguage());
        log.info("代码长度: {} 字符", executeCodeRequest.getCode() != null ? executeCodeRequest.getCode().length() : 0);
        log.info("测试用例数量: {}", executeCodeRequest.getInputList() != null ? executeCodeRequest.getInputList().size() : 0);
        
        try {
            String json = JSONUtil.toJsonStr(executeCodeRequest);
            log.debug("请求参数: {}", json);
            
            String responseStr = HttpUtil.createPost(REMOTE_SANDBOX_URL)
                    .header(AUTH_REQUEST_HEADER, AUTH_HEADER_SECRET)
                    .header("Content-Type", "application/json")
                    .body(json)
                    .timeout(30000)
                    .execute()
                    .body();
            
            if (StringUtils.isBlank(responseStr)) {
                log.error("远程沙箱返回空响应");
                throw new BusinessException(ErrorCode.API_REQUEST_ERROR, "远程沙箱返回空响应");
            }
            
            log.info("远程沙箱响应成功，响应长度: {} 字符", responseStr.length());
            log.debug("响应内容: {}", responseStr);
            
            ExecuteCodeResponse response = JSONUtil.toBean(responseStr, ExecuteCodeResponse.class);
            
            log.info("========== 远程代码沙箱执行完成 ==========");
            log.info("状态: {}, 输出数量: {}", response.getStatus(), 
                    response.getOutputList() != null ? response.getOutputList().size() : 0);
            
            return response;
            
        } catch (BusinessException e) {
            log.error("远程沙箱业务异常: {}", e.getMessage());
            throw e;
        } catch (Exception e) {
            log.error("远程沙箱调用异常", e);
            throw new BusinessException(ErrorCode.API_REQUEST_ERROR, "远程沙箱调用失败: " + e.getMessage());
        }
    }
}

package com.sws.ojbackendjudgeservice.judge.codesandbox.impl;


import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.sws.backendmodel.model.codesandbox.ExecuteCodeRequest;
import com.sws.backendmodel.model.codesandbox.ExecuteCodeResponse;
import com.sws.backendmodel.model.codesandbox.JudgeInfo;
import com.sws.ojbackendjudgeservice.judge.codesandbox.CodeSandbox;
import com.sws.swsbackendcommon.common.ErrorCode;
import com.sws.swsbackendcommon.exception.BusinessException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;

import java.util.ArrayList;
import java.util.List;

@Slf4j
public class ThirdPartyCodeSandbox implements CodeSandbox {
    
    @Value("${codesandbox.piston.url:https://emkc.org/api/v2/piston/execute}")
    private String pistonApiUrl;
    
    @Override
    public ExecuteCodeResponse executeCode(ExecuteCodeRequest executeCodeRequest) {
        log.info("使用第三方代码沙箱（Piston）");
        
        List<String> inputList = executeCodeRequest.getInputList();
        String code = executeCodeRequest.getCode();
        String language = mapLanguage(executeCodeRequest.getLanguage());
        
        ExecuteCodeResponse response = new ExecuteCodeResponse();
        List<String> outputList = new ArrayList<>();
        JudgeInfo judgeInfo = new JudgeInfo();
        
        long totalTime = 0L;
        long maxMemory = 0L;
        boolean hasError = false;
        
        if (inputList == null || inputList.isEmpty()) {
            inputList = new ArrayList<>();
            inputList.add("");
        }
        
        for (int i = 0; i < inputList.size(); i++) {
            String input = inputList.get(i);
            try {
                log.info("执行第 {}/{} 个测试用例", i + 1, inputList.size());
                
                JSONObject requestBody = new JSONObject();
                requestBody.set("language", language);
                requestBody.set("version", "*");
                
                JSONArray files = new JSONArray();
                JSONObject file = new JSONObject();
                file.set("content", code);
                files.add(file);
                requestBody.set("files", files);
                
                if (input != null && !input.isEmpty()) {
                    requestBody.set("stdin", input);
                }
                
                HttpResponse httpResponse = HttpRequest.post(pistonApiUrl)
                        .header("Content-Type", "application/json")
                        .body(requestBody.toString())
                        .timeout(10000)
                        .execute();
                
                if (!httpResponse.isOk()) {
                    int status = httpResponse.getStatus();
                    String errorMsg = "Piston API 调用失败: " + status;
                    
                    if (status == 401) {
                        errorMsg = "Piston API 认证失败或已禁用，请自行部署 Piston 服务";
                        log.error("Piston API 返回 401，公共 API 可能已限制访问");
                    } else if (status == 429) {
                        errorMsg = "Piston API 速率限制超限，建议自行部署或使用远程沙箱";
                        log.warn("Piston API 速率限制：测试用例数量过多导致超限");
                    }
                    
                    throw new BusinessException(ErrorCode.API_REQUEST_ERROR, errorMsg);
                }
                
                JSONObject result = JSONUtil.parseObj(httpResponse.body());
                JSONObject runResult = result.getJSONObject("run");
                
                if (runResult == null) {
                    throw new BusinessException(ErrorCode.API_REQUEST_ERROR, "Piston 返回结果格式错误");
                }
                
                String stdout = runResult.getStr("stdout", "");
                String stderr = runResult.getStr("stderr", "");
                String compileOutput = runResult.getStr("compile_output", "");
                
                if (stderr != null && !stderr.isEmpty()) {
                    outputList.add(stderr);
                    hasError = true;
                } else if (compileOutput != null && !compileOutput.isEmpty()) {
                    outputList.add(compileOutput);
                    hasError = true;
                } else {
                    outputList.add(stdout != null ? stdout : "");
                }
                
                Long time = runResult.getLong("time", 0L);
                if (time != null) {
                    totalTime += time;
                }
                
                Long memory = runResult.getLong("memory", 0L);
                if (memory != null && memory > maxMemory) {
                    maxMemory = memory;
                }
                
                if (i < inputList.size() - 1) {
                    Thread.sleep(200);
                }
                
            } catch (BusinessException e) {
                throw e;
            } catch (Exception e) {
                log.error("Piston API 调用异常（第 {} 个测试用例）", i + 1, e);
                outputList.add("执行错误: " + e.getMessage());
                hasError = true;
            }
        }
        
        response.setOutputList(outputList);
        
        judgeInfo.setTime(totalTime);
        judgeInfo.setMemory(maxMemory);
        
        if (hasError) {
            judgeInfo.setMessage("Runtime Error");
            response.setStatus(2);
        } else {
            judgeInfo.setMessage("Accepted");
            response.setStatus(1);
        }
        
        response.setJudgeInfo(judgeInfo);
        response.setMessage("执行完成");
        
        return response;
    }
    
    private String mapLanguage(String language) {
        if (language == null) {
            return "java";
        }
        
        switch (language.toLowerCase()) {
            case "cpp":
            case "c++":
                return "cpp";
            case "python":
            case "python3":
                return "python";
            case "go":
            case "golang":
                return "go";
            case "java":
                return "java";
            default:
                return language.toLowerCase();
        }
    }
}

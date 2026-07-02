package com.sws.ojbackendjudgeservice.judge.strategy;

import cn.hutool.json.JSONUtil;
import com.sws.backendmodel.model.codesandbox.JudgeInfo;
import com.sws.backendmodel.model.dto.question.JudgeCase;
import com.sws.backendmodel.model.dto.question.JudgeConfig;
import com.sws.backendmodel.model.entity.Question;
import com.sws.backendmodel.model.enums.JudgeInfoMessageEnum;

import java.util.List;

/**
 * 默认判题策略
 */
public class DefaultJudgeStrategy implements JudgeStrategy {

    /**
     * 执行判题
     * @param judgeContext
     * @return
     */
    @Override
    public JudgeInfo doJudge(JudgeContext judgeContext) {
        JudgeInfo judgeInfo = judgeContext.getJudgeInfo();
        Long memory = judgeInfo.getMemory();
        Long time = judgeInfo.getTime();
        List<String> inputList = judgeContext.getInputList();
        List<String> outputList = judgeContext.getOutputList();
        Question question = judgeContext.getQuestion();
        List<JudgeCase> judgeCaseList = judgeContext.getJudgeCaseList();
        
        if (judgeInfo.getMessage() != null && 
            (JudgeInfoMessageEnum.COMPILE_ERROR.getValue().equals(judgeInfo.getMessage()) ||
             JudgeInfoMessageEnum.RUNTIME_ERROR.getValue().equals(judgeInfo.getMessage()))) {
            JudgeInfo judgeInfoResponse = new JudgeInfo();
            judgeInfoResponse.setMessage(judgeInfo.getMessage());
            judgeInfoResponse.setMemory(memory != null ? memory : 0L);
            judgeInfoResponse.setTime(time != null ? time : 0L);
            return judgeInfoResponse;
        }
        
        JudgeInfoMessageEnum judgeInfoMessageEnum = JudgeInfoMessageEnum.ACCEPTED;
        JudgeInfo judgeInfoResponse = new JudgeInfo();
        judgeInfoResponse.setMemory(memory);
        judgeInfoResponse.setTime(time);
        if (outputList.size() != inputList.size()) {
            judgeInfoMessageEnum = JudgeInfoMessageEnum.WRONG_ANSWER;
            judgeInfoResponse.setMessage(judgeInfoMessageEnum.getValue());
            return judgeInfoResponse;
        }
        for (int i = 0; i < judgeCaseList.size(); i++) {
            JudgeCase judgeCase = judgeCaseList.get(i);
            String expectedOutput = normalizeOutput(judgeCase.getOutput());
            String actualOutput = normalizeOutput(outputList.get(i));
            if (!expectedOutput.equals(actualOutput)) {
                judgeInfoMessageEnum = JudgeInfoMessageEnum.WRONG_ANSWER;
                judgeInfoResponse.setMessage(judgeInfoMessageEnum.getValue());
                return judgeInfoResponse;
            }
        }
        // 判断题目限制
        String judgeConfigStr = question.getJudgeConfig();
        JudgeConfig judgeConfig = JSONUtil.toBean(judgeConfigStr, JudgeConfig.class);
        Long needMemoryLimit = judgeConfig.getMemoryLimit();
        Long needTimeLimit = judgeConfig.getTimeLimit();
        
        // 空值保护：只有当 memory 不为 null 时才检查内存限制
        if (memory != null && needMemoryLimit != null && memory > needMemoryLimit) {
            judgeInfoMessageEnum = JudgeInfoMessageEnum.MEMORY_LIMIT_EXCEEDED;
            judgeInfoResponse.setMessage(judgeInfoMessageEnum.getValue());
            return judgeInfoResponse;
        }
        
        // 空值保护：只有当 time 不为 null 时才检查时间限制
        if (time != null && needTimeLimit != null && time > needTimeLimit) {
            judgeInfoMessageEnum = JudgeInfoMessageEnum.TIME_LIMIT_EXCEEDED;
            judgeInfoResponse.setMessage(judgeInfoMessageEnum.getValue());
            return judgeInfoResponse;
        }
        
        judgeInfoResponse.setMessage(judgeInfoMessageEnum.getValue());
        return judgeInfoResponse;
    }

    private String normalizeOutput(String output) {
        if (output == null) {
            return "";
        }
        return output.trim().replaceAll("\\r\\n", "\n").replaceAll("\\n+", "\n");
    }
}

package com.sws.ojbackendjudgeservice.judge.strategy;

import cn.hutool.json.JSONUtil;
import com.sws.backendmodel.model.codesandbox.JudgeInfo;
import com.sws.backendmodel.model.dto.question.JudgeCase;
import com.sws.backendmodel.model.dto.question.JudgeConfig;
import com.sws.backendmodel.model.entity.Question;
import com.sws.backendmodel.model.enums.JudgeInfoMessageEnum;

import java.util.List;
import java.util.Optional;

/**
 * Python 语言判题策略
 * 特点：
 * 1. 解释型语言，执行速度慢，时间限制通常是 C/C++ 的 2-3 倍
 * 2. 内存占用较高（解释器开销）
 * 3. 无需编译步骤
 * 4. 可能有缩进错误等语法错误
 */
public class PythonLanguageJudgeStrategy implements JudgeStrategy {

    private static final double PYTHON_TIME_MULTIPLIER = 2.5;
    private static final double PYTHON_MEMORY_MULTIPLIER = 1.5;

    @Override
    public JudgeInfo doJudge(JudgeContext judgeContext) {
        JudgeInfo judgeInfo = judgeContext.getJudgeInfo();
        Long memory = Optional.ofNullable(judgeInfo.getMemory()).orElse(0L);
        Long time = Optional.ofNullable(judgeInfo.getTime()).orElse(0L);
        List<String> inputList = judgeContext.getInputList();
        List<String> outputList = judgeContext.getOutputList();
        Question question = judgeContext.getQuestion();
        List<JudgeCase> judgeCaseList = judgeContext.getJudgeCaseList();

        if (judgeInfo.getMessage() != null &&
                (JudgeInfoMessageEnum.COMPILE_ERROR.getValue().equals(judgeInfo.getMessage()) ||
                        JudgeInfoMessageEnum.RUNTIME_ERROR.getValue().equals(judgeInfo.getMessage()))) {
            JudgeInfo judgeInfoResponse = new JudgeInfo();
            judgeInfoResponse.setMessage(judgeInfo.getMessage());
            judgeInfoResponse.setMemory(memory);
            judgeInfoResponse.setTime(time);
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

        String judgeConfigStr = question.getJudgeConfig();
        JudgeConfig judgeConfig = JSONUtil.toBean(judgeConfigStr, JudgeConfig.class);
        Long needMemoryLimit = judgeConfig.getMemoryLimit();
        Long needTimeLimit = judgeConfig.getTimeLimit();

        long adjustedMemoryLimit = (long) (needMemoryLimit * PYTHON_MEMORY_MULTIPLIER);
        if (memory > adjustedMemoryLimit) {
            judgeInfoMessageEnum = JudgeInfoMessageEnum.MEMORY_LIMIT_EXCEEDED;
            judgeInfoResponse.setMessage(judgeInfoMessageEnum.getValue());
            return judgeInfoResponse;
        }

        long adjustedTimeLimit = (long) (needTimeLimit * PYTHON_TIME_MULTIPLIER);
        if (time > adjustedTimeLimit) {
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

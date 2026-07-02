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
 * C++ 语言判题策略
 * 特点：
 * 1. STL 容器可能占用额外内存
 * 2. cin/cout 比 scanf/printf 慢，时间宽容度稍高
 * 3. 支持异常处理
 */
public class CppLanguageJudgeStrategy implements JudgeStrategy {

    private static final long CPP_TIME_BUFFER = 1000L;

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

        if (memory > needMemoryLimit) {
            judgeInfoMessageEnum = JudgeInfoMessageEnum.MEMORY_LIMIT_EXCEEDED;
            judgeInfoResponse.setMessage(judgeInfoMessageEnum.getValue());
            return judgeInfoResponse;
        }

        long bufferedTimeLimit = needTimeLimit + CPP_TIME_BUFFER;
        if (time > bufferedTimeLimit) {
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

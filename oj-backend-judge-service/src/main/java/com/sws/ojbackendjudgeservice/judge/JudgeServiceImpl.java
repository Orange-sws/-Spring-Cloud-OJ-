package com.sws.ojbackendjudgeservice.judge;

import cn.hutool.json.JSONUtil;
import com.sws.backendmodel.model.codesandbox.ExecuteCodeRequest;
import com.sws.backendmodel.model.codesandbox.ExecuteCodeResponse;
import com.sws.backendmodel.model.codesandbox.JudgeInfo;
import com.sws.backendmodel.model.dto.question.JudgeCase;
import com.sws.backendmodel.model.entity.Question;
import com.sws.backendmodel.model.entity.QuestionSubmit;
import com.sws.backendmodel.model.enums.JudgeInfoMessageEnum;
import com.sws.backendmodel.model.enums.QuestionSubmitStatusEnum;
import com.sws.ojbackendjudgeservice.judge.codesandbox.CodeSandbox;
import com.sws.ojbackendjudgeservice.judge.codesandbox.CodeSandboxProxy;
import com.sws.ojbackendjudgeservice.judge.codesandbox.impl.RemoteCodeSandbox;
import com.sws.ojbackendjudgeservice.judge.strategy.JudgeContext;
import com.sws.ojbackendserviceclient.service.QuestionFeignClient;
import com.sws.swsbackendcommon.common.ErrorCode;
import com.sws.swsbackendcommon.exception.BusinessException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import jakarta.annotation.Resource;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
public class JudgeServiceImpl implements JudgeService {

    @Resource
    private QuestionFeignClient questionFeignClient;

    @Resource
    private JudgeManager judgeManager;

    @Value("${codesandbox.type: example}")
    private String type;


    @Override
    public QuestionSubmit doJudge(long questionSubmitId) {
        QuestionSubmit questionSubmit = null;
        try {
            // 1）传入题目的提交 id，获取到对应的题目、提交信息（包含代码、编程语言等）
            questionSubmit = questionFeignClient.getQuestionSubmitById(questionSubmitId);
            if (questionSubmit == null) {
                throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "提交信息不存在");
            }
            
            log.info("========== 判题开始 ==========");
            log.info("提交ID: {}", questionSubmitId);
            log.info("题目ID: {}", questionSubmit.getQuestionId());
            log.info("用户ID: {}", questionSubmit.getUserId());
            log.info("语言: {}", questionSubmit.getLanguage());
            log.info("代码前100字符: {}", questionSubmit.getCode() != null ? questionSubmit.getCode().substring(0, Math.min(100, questionSubmit.getCode().length())) : "null");
            log.info("状态: {}", questionSubmit.getStatus());
            
            Long questionId = questionSubmit.getQuestionId();
            Question question = questionFeignClient.getQuestionById(questionId);
            if (question == null) {
                throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "题目不存在");
            }
            // 2）如果题目提交状态不为等待中，就不用重复执行了
            if (!questionSubmit.getStatus().equals(QuestionSubmitStatusEnum.WAITING.getValue())) {
                throw new BusinessException(ErrorCode.OPERATION_ERROR, "题目正在判题中");
            }
            // 3）更改判题（题目提交）的状态为 "判题中"，防止重复执行
            QuestionSubmit questionSubmitUpdate = new QuestionSubmit();
            questionSubmitUpdate.setId(questionSubmitId);
            questionSubmitUpdate.setStatus(QuestionSubmitStatusEnum.RUNNING.getValue());
            boolean update = questionFeignClient.updateQuestionSubmitById(questionSubmitUpdate);
            if (!update) {
                throw new BusinessException(ErrorCode.SYSTEM_ERROR, "题目状态更新错误");
            }
            // 4）调用沙箱，获取到执行结果
            String language = questionSubmit.getLanguage();
            CodeSandbox codeSandbox = selectCodeSandbox(language);
            codeSandbox = new CodeSandboxProxy(codeSandbox);
            String code = questionSubmit.getCode();
            // 获取输入用例
            String judgeCaseStr = question.getJudgeCase();
            List<JudgeCase> judgeCaseList = JSONUtil.toList(judgeCaseStr, JudgeCase.class);
            List<String> inputList = judgeCaseList.stream().map(JudgeCase::getInput).collect(Collectors.toList());
            
            log.info("准备调用沙箱:");
            log.info("  - 语言参数: {}", language);
            log.info("  - 代码长度: {} 字符", code != null ? code.length() : 0);
            log.info("  - 测试用例数: {}", inputList.size());
            
            ExecuteCodeRequest executeCodeRequest = ExecuteCodeRequest.builder()
                    .code(code)
                    .language(language)
                    .inputList(inputList)
                    .build();
            
            log.info("发送请求到远程沙箱...");
            ExecuteCodeResponse executeCodeResponse = codeSandbox.executeCode(executeCodeRequest);
            
            log.info("沙箱响应:");
            log.info("  - 状态: {}", executeCodeResponse.getStatus());
            log.info("  - 消息: {}", executeCodeResponse.getMessage());
            if (executeCodeResponse.getOutputList() != null) {
                log.info("  - 输出数量: {}", executeCodeResponse.getOutputList().size());
                for (int i = 0; i < executeCodeResponse.getOutputList().size(); i++) {
                    log.info("  - 输出[{}]: {}", i + 1, executeCodeResponse.getOutputList().get(i));
                }
            }
            if (executeCodeResponse.getJudgeInfo() != null) {
                log.info("  - 判题信息: {}", JSONUtil.toJsonStr(executeCodeResponse.getJudgeInfo()));
            }
            
            List<String> outputList = executeCodeResponse.getOutputList();
            // 5）根据沙箱的执行结果，设置题目的判题状态和信息
            JudgeContext judgeContext = new JudgeContext();
            judgeContext.setJudgeInfo(executeCodeResponse.getJudgeInfo());
            judgeContext.setInputList(inputList);
            judgeContext.setOutputList(outputList);
            judgeContext.setJudgeCaseList(judgeCaseList);
            judgeContext.setQuestion(question);
            judgeContext.setQuestionSubmit(questionSubmit);
            JudgeInfo judgeInfo = judgeManager.doJudge(judgeContext);
            
            log.info("========== 判题结果 ==========");
            log.info("判题信息: {}", JSONUtil.toJsonStr(judgeInfo));
            log.info("判题消息: {}", judgeInfo.getMessage());
            
            Integer finalStatus = QuestionSubmitStatusEnum.SUCCEED.getValue();
            boolean isAccepted = false;
            
            if (JudgeInfoMessageEnum.COMPILE_ERROR.getValue().equals(judgeInfo.getMessage())) {
                log.warn("判题失败：编译错误");
                finalStatus = QuestionSubmitStatusEnum.FAILED.getValue();
            } else if (JudgeInfoMessageEnum.WRONG_ANSWER.getValue().equals(judgeInfo.getMessage())) {
                log.warn("判题失败：答案错误");
                finalStatus = QuestionSubmitStatusEnum.FAILED.getValue();
            } else if (JudgeInfoMessageEnum.MEMORY_LIMIT_EXCEEDED.getValue().equals(judgeInfo.getMessage())) {
                log.warn("判题失败：内存溢出");
                finalStatus = QuestionSubmitStatusEnum.FAILED.getValue();
            } else if (JudgeInfoMessageEnum.TIME_LIMIT_EXCEEDED.getValue().equals(judgeInfo.getMessage())) {
                log.warn("判题失败：超时");
                finalStatus = QuestionSubmitStatusEnum.FAILED.getValue();
            } else if (JudgeInfoMessageEnum.RUNTIME_ERROR.getValue().equals(judgeInfo.getMessage())) {
                log.warn("判题失败：运行错误");
                finalStatus = QuestionSubmitStatusEnum.FAILED.getValue();
            } else if (JudgeInfoMessageEnum.ACCEPTED.getValue().equals(judgeInfo.getMessage())) {
                log.info("判题成功：答案正确");
                isAccepted = true;
            } else {
                log.warn("未知判题结果，默认为失败。消息: {}", judgeInfo.getMessage());
                finalStatus = QuestionSubmitStatusEnum.FAILED.getValue();
            }
            
            log.info("最终状态: {} (2=成功, 3=失败)", finalStatus);
            log.info("是否通过: {}", isAccepted);
            
            questionSubmitUpdate = new QuestionSubmit();
            questionSubmitUpdate.setId(questionSubmitId);
            questionSubmitUpdate.setStatus(finalStatus);
            questionSubmitUpdate.setJudgeInfo(JSONUtil.toJsonStr(judgeInfo));
            update = questionFeignClient.updateQuestionSubmitById(questionSubmitUpdate);
            if (!update) {
                throw new BusinessException(ErrorCode.SYSTEM_ERROR, "题目状态更新错误");
            }
            
            // 如果判题通过，更新题目通过数
            if (isAccepted) {
                boolean updateAcceptedNum = questionFeignClient.updateAcceptedNum(questionId, 1);
                if (!updateAcceptedNum) {
                    log.error("更新题目通过数失败，questionId: {}", questionId);
                }
            }
        } catch (Exception e) {
            log.error("判题失败，questionSubmitId: {}, 错误: {}", questionSubmitId, e.getMessage(), e);
            QuestionSubmit failUpdate = new QuestionSubmit();
            failUpdate.setId(questionSubmitId);
            failUpdate.setStatus(QuestionSubmitStatusEnum.FAILED.getValue());
            failUpdate.setJudgeInfo("{\"message\":\"判题异常: " + e.getMessage() + "\"}");
            questionFeignClient.updateQuestionSubmitById(failUpdate);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "判题失败: " + e.getMessage());
        }
        return questionFeignClient.getQuestionSubmitById(questionSubmitId);
    }
    
    private CodeSandbox selectCodeSandbox(String language) {
        log.info("使用本地远程沙箱执行 {} 代码", language);
        return new RemoteCodeSandbox();
    }
}

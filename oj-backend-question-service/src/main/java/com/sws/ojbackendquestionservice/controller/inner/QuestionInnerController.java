package com.sws.ojbackendquestionservice.controller.inner;

import com.sws.backendmodel.model.entity.Question;
import com.sws.backendmodel.model.entity.QuestionSubmit;
import com.sws.ojbackendquestionservice.service.QuestionService;
import com.sws.ojbackendquestionservice.service.QuestionSubmitService;
import com.sws.ojbackendserviceclient.service.QuestionFeignClient;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;

/**
 * 该服务仅用于内部调用
 */

@RestController
@RequestMapping("/inner")

public class QuestionInnerController implements QuestionFeignClient {

    @Resource
    private QuestionService questionService;
    @Resource
    private QuestionSubmitService questionSubmitService;

    @Override
    @GetMapping("/get/id")
    public Question getQuestionById(@RequestParam("questionId") long questionId) {
        return questionService.getById(questionId);
    }

    @Override
    @GetMapping("/question_submit/get/id")
    public QuestionSubmit getQuestionSubmitById(@RequestParam("questionSubmitId") long questionSubmitId) {
        return questionSubmitService.getById(questionSubmitId);
    }

    @Override
    @PostMapping("/question_submit/update")
    public Boolean updateQuestionSubmitById(@RequestBody QuestionSubmit questionSubmit) {
        return questionSubmitService.updateById(questionSubmit);
    }

    /**
     * 更新题目提交数
     *
     * @param questionId 题目ID
     * @param increment 增量
     * @return 是否成功
     */
    @PostMapping("/update/submit_num")
    public Boolean updateSubmitNum(@RequestParam("questionId") Long questionId, 
                                    @RequestParam("increment") int increment) {
        return questionService.updateSubmitNum(questionId, increment);
    }

    /**
     * 更新题目通过数
     *
     * @param questionId 题目ID
     * @param increment 增量
     * @return 是否成功
     */
    @PostMapping("/update/accepted_num")
    public Boolean updateAcceptedNum(@RequestParam("questionId") Long questionId, 
                                      @RequestParam("increment") int increment) {
        return questionService.updateAcceptedNum(questionId, increment);
    }
}

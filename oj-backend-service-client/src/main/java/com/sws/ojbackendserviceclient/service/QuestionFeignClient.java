package com.sws.ojbackendserviceclient.service;

import com.sws.backendmodel.model.entity.Question;
import com.sws.backendmodel.model.entity.QuestionSubmit;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

/**
* 针对表【question(题目)】的数据库操作Service
*/
@FeignClient(name = "oj-backend-question-service", path = "/api/question/inner")
public interface QuestionFeignClient{

    /**
     * 根据 id 获取题目
     *
     * @param questionId
     * @return
     */
    @GetMapping("/get/id")
    Question getQuestionById(@RequestParam("questionId") long questionId);

    /**
     * 根据 id 获取题目提交
     *
     * @param questionSubmitId
     * @return
     */
    @GetMapping("/question_submit/get/id")
    QuestionSubmit getQuestionSubmitById(@RequestParam("questionSubmitId") long questionSubmitId);

    /**
     * 更新题目提交
     *
     * @param questionSubmit
     * @return
     */
    @PostMapping("/question_submit/update")
    Boolean updateQuestionSubmitById(@RequestBody QuestionSubmit questionSubmit);

    /**
     * 更新题目提交数
     *
     * @param questionId 题目ID
     * @param increment 增量
     * @return 是否成功
     */
    @PostMapping("/update/submit_num")
    Boolean updateSubmitNum(@RequestParam("questionId") Long questionId, 
                            @RequestParam("increment") int increment);

    /**
     * 更新题目通过数
     *
     * @param questionId 题目ID
     * @param increment 增量
     * @return 是否成功
     */
    @PostMapping("/update/accepted_num")
    Boolean updateAcceptedNum(@RequestParam("questionId") Long questionId, 
                               @RequestParam("increment") int increment);

}

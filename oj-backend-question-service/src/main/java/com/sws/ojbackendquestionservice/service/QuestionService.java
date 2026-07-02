package com.sws.ojbackendquestionservice.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.sws.backendmodel.model.dto.question.QuestionQueryRequest;
import com.sws.backendmodel.model.entity.Question;
import com.sws.backendmodel.model.vo.QuestionVO;

import jakarta.servlet.http.HttpServletRequest;

/**
 * 针对表【question(题目)】的数据库操作Service
*/
public interface QuestionService extends IService<Question> {


    /**
     * 校验
     *
     * @param question
     * @param add
     */
    void validQuestion(Question question, boolean add);

    /**
     * 获取查询条件
     *
     * @param questionQueryRequest
     * @return
     */
    QueryWrapper<Question> getQueryWrapper(QuestionQueryRequest questionQueryRequest);
    
    /**
     * 获取题目封装
     *
     * @param question
     * @param request
     * @return
     */
    QuestionVO getQuestionVO(Question question, HttpServletRequest request);

    /**
     * 分页获取题目封装
     *
     * @param questionPage
     * @param request
     * @return
     */
    Page<QuestionVO> getQuestionVOPage(Page<Question> questionPage, HttpServletRequest request);

    /**
     * 更新题目提交数
     *
     * @param questionId 题目ID
     * @param increment 增量（通常为1）
     * @return 是否成功
     */
    boolean updateSubmitNum(Long questionId, int increment);

    /**
     * 更新题目通过数
     *
     * @param questionId 题目ID
     * @param increment 增量（通常为1）
     * @return 是否成功
     */
    boolean updateAcceptedNum(Long questionId, int increment);
}

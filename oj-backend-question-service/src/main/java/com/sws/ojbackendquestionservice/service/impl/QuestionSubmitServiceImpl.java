package com.sws.ojbackendquestionservice.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sws.backendmodel.model.dto.questionsubmit.QuestionSubmitAddRequest;
import com.sws.backendmodel.model.dto.questionsubmit.QuestionSubmitQueryRequest;
import com.sws.backendmodel.model.entity.Question;
import com.sws.backendmodel.model.entity.QuestionSubmit;
import com.sws.backendmodel.model.entity.User;
import com.sws.backendmodel.model.enums.QuestionSubmitLanguageEnum;
import com.sws.backendmodel.model.enums.QuestionSubmitStatusEnum;
import com.sws.backendmodel.model.vo.QuestionSubmitVO;
import com.sws.ojbackendquestionservice.mapper.QuestionSubmitMapper;
import com.sws.ojbackendquestionservice.message.MyMessageProducer;
import com.sws.ojbackendquestionservice.service.QuestionService;
import com.sws.ojbackendquestionservice.service.QuestionSubmitService;
import com.sws.ojbackendserviceclient.service.JudgeFeignClient;
import com.sws.ojbackendserviceclient.service.UserFeignClient;
import com.sws.swsbackendcommon.common.ErrorCode;
import com.sws.swsbackendcommon.constant.CommonConstant;
import com.sws.swsbackendcommon.exception.BusinessException;
import com.sws.swsbackendcommon.utils.SqlUtils;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import jakarta.annotation.Resource;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 针对表【question_submit(题目提交)】的数据库操作Service实现
*/
@Slf4j
@Service
public class QuestionSubmitServiceImpl extends ServiceImpl<QuestionSubmitMapper, QuestionSubmit>
    implements QuestionSubmitService {
    
    @Resource
    private QuestionService questionService;

    @Resource
    private UserFeignClient userFeignClient;

    @Resource
    @Lazy
    private JudgeFeignClient judgeFeignClient;

    @Resource
    private MyMessageProducer myMessageProducer;

    /**
     * 提交题目
     *
     * @param questionSubmitAddRequest
     * @param loginUser
     * @return
     */
    @Override
    public long doQuestionSubmit(QuestionSubmitAddRequest questionSubmitAddRequest, User loginUser) {
        // 校验编程语言是否合法
        String language = questionSubmitAddRequest.getLanguage();
        QuestionSubmitLanguageEnum languageEnum = QuestionSubmitLanguageEnum.getEnumByValue(language);
        if (languageEnum == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "编程语言错误");
        }
        long questionId = questionSubmitAddRequest.getQuestionId();
        // 判断实体是否存在，根据类别获取实体
        Question question = questionService.getById(questionId);
        if (question == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR);
        }
        // 是否已提交题目
        long userId = loginUser.getId();
        // 每个用户串行提交题目
        QuestionSubmit questionSubmit = new QuestionSubmit();
        questionSubmit.setUserId(userId);
        questionSubmit.setQuestionId(questionId);
        questionSubmit.setCode(questionSubmitAddRequest.getCode());
        questionSubmit.setLanguage(language);
        // 设置初始状态
        questionSubmit.setStatus(QuestionSubmitStatusEnum.WAITING.getValue());
        questionSubmit.setJudgeInfo("{}");
        boolean save = this.save(questionSubmit);
        if (!save){
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "数据插入失败");
        }
        
        // 更新题目提交数
        boolean updateSubmitNum = questionService.updateSubmitNum(questionId, 1);
        if (!updateSubmitNum) {
            log.error("更新题目提交数失败，questionId: {}", questionId);
        }
        
        Long questionSubmitId = questionSubmit.getId();
        //发送消息
        myMessageProducer.sendMessage("code_exchange", "my_routingKey", questionSubmitId.toString());
        return questionSubmitId;
    }


    /**
     * 获取查询包装类（用户根据哪些字段查询，根据前端传来的请求对象，得到 mybatis 框架支持的查询 QueryWrapper 类）
     *
     * @param questionSubmitQueryRequest
     * @return
     */
    @Override
    public QueryWrapper<QuestionSubmit> getQueryWrapper(QuestionSubmitQueryRequest questionSubmitQueryRequest) {
        QueryWrapper<QuestionSubmit> queryWrapper = new QueryWrapper<>();
        if (questionSubmitQueryRequest == null) {
            return queryWrapper;
        }
        String language = questionSubmitQueryRequest.getLanguage();
        Integer status = questionSubmitQueryRequest.getStatus();
        Long questionId = questionSubmitQueryRequest.getQuestionId();
        Long userId = questionSubmitQueryRequest.getUserId();
        String sortField = questionSubmitQueryRequest.getSortField();
        String sortOrder = questionSubmitQueryRequest.getSortOrder();

        // 拼接查询条件
        queryWrapper.eq(StringUtils.isNotBlank(language), "language", language);
        queryWrapper.eq(ObjectUtils.isNotEmpty(userId), "userId", userId);
        queryWrapper.eq(ObjectUtils.isNotEmpty(questionId), "questionId", questionId);
        queryWrapper.eq(QuestionSubmitStatusEnum.getEnumByValue(status) != null, "status", status);
        queryWrapper.eq("isDelete", false);
        queryWrapper.orderBy(SqlUtils.validSortField(sortField), sortOrder.equals(CommonConstant.SORT_ORDER_ASC),
                sortField);
        return queryWrapper;
    }

    @Override
    public QuestionSubmitVO getQuestionSubmitVO(QuestionSubmit questionSubmit, User loginUser) {
        QuestionSubmitVO questionSubmitVO = QuestionSubmitVO.objToVo(questionSubmit);
        // 脱敏：仅本人和管理员能看见自己（提交 userId 和登录用户 id 不同）提交的代码
        long userId = loginUser.getId();
        // 处理脱敏
        if (userId != questionSubmit.getUserId() && !userFeignClient.isAdmin(loginUser)) {
            questionSubmitVO.setCode(null);
        }
        
        // 关联查询题目信息
        Long questionId = questionSubmit.getQuestionId();
        if (questionId != null) {
            Question question = questionService.getById(questionId);
            if (question != null) {
                questionSubmitVO.setQuestionVO(questionService.getQuestionVO(question, null));
            }
        }
        
        return questionSubmitVO;
    }

    @Override
    public Page<QuestionSubmitVO> getQuestionSubmitVOPage(Page<QuestionSubmit> questionSubmitPage, User loginUser) {
        List<QuestionSubmit> questionSubmitList = questionSubmitPage.getRecords();
        Page<QuestionSubmitVO> questionSubmitVOPage = new Page<>(questionSubmitPage.getCurrent(), questionSubmitPage.getSize(), questionSubmitPage.getTotal());
        if (CollectionUtils.isEmpty(questionSubmitList)) {
            return questionSubmitVOPage;
        }
        
        // 批量查询题目信息，避免 N+1 问题
        Set<Long> questionIdSet = questionSubmitList.stream()
                .map(QuestionSubmit::getQuestionId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        
        Map<Long, Question> questionMap = new HashMap<>();
        if (!questionIdSet.isEmpty()) {
            questionMap = questionService.listByIds(questionIdSet).stream()
                    .collect(Collectors.toMap(Question::getId, q -> q));
        }
        
        // 批量查询用户信息，避免 N+1 问题
        Set<Long> userIdSet = questionSubmitList.stream()
                .map(QuestionSubmit::getUserId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        
        Map<Long, User> userMap = new HashMap<>();
        if (!userIdSet.isEmpty()) {
            userMap = userFeignClient.listByIds(userIdSet).stream()
                    .collect(Collectors.toMap(User::getId, u -> u));
        }
        
        final Map<Long, Question> finalQuestionMap = questionMap;
        final Map<Long, User> finalUserMap = userMap;
        
        List<QuestionSubmitVO> questionSubmitVOList = questionSubmitList.stream()
                .map(questionSubmit -> {
                    QuestionSubmitVO vo = getQuestionSubmitVO(questionSubmit, loginUser);
                    
                    // 填充题目信息
                    Question question = finalQuestionMap.get(questionSubmit.getQuestionId());
                    if (question != null) {
                        vo.setQuestionVO(questionService.getQuestionVO(question, null));
                    }
                    
                    // 填充用户信息
                    User user = finalUserMap.get(questionSubmit.getUserId());
                    if (user != null) {
                        vo.setUserVO(userFeignClient.getUserVO(user));
                    }
                    
                    return vo;
                })
                .collect(Collectors.toList());
        
        questionSubmitVOPage.setRecords(questionSubmitVOList);
        return questionSubmitVOPage;
    }


}





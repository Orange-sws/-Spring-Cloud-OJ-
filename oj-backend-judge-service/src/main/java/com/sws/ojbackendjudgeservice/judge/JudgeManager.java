package com.sws.ojbackendjudgeservice.judge;

import com.sws.backendmodel.model.codesandbox.JudgeInfo;
import com.sws.backendmodel.model.entity.QuestionSubmit;
import com.sws.ojbackendjudgeservice.judge.strategy.*;
import org.springframework.stereotype.Service;

@Service
public class JudgeManager {

    JudgeInfo doJudge(JudgeContext judgeContext) {
        QuestionSubmit questionSubmit = judgeContext.getQuestionSubmit();
        String language = questionSubmit.getLanguage();
        JudgeStrategy judgeStrategy = getJudgeStrategy(language);
        return judgeStrategy.doJudge(judgeContext);
    }

    private JudgeStrategy getJudgeStrategy(String language) {
        if (language == null) {
            return new DefaultJudgeStrategy();
        }
        
        switch (language.toLowerCase()) {
            case "java":
                return new JavaLanguageJudgeStrategy();
            case "c":
                return new CLanguageJudgeStrategy();
            case "cpp":
            case "c++":
                return new CppLanguageJudgeStrategy();
            case "python":
            case "python3":
                return new PythonLanguageJudgeStrategy();
            default:
                return new DefaultJudgeStrategy();
        }
    }

}

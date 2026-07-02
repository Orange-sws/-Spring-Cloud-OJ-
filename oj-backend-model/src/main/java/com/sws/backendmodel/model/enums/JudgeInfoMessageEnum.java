package com.sws.backendmodel.model.enums;

import org.apache.commons.lang3.ObjectUtils;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 判题信息消息枚举
 */
public enum JudgeInfoMessageEnum {

    ACCEPTED("成功", "Accepted", 0),
    WRONG_ANSWER("答案错误", "Wrong Answer", 1),
    COMPILE_ERROR("编译错误", "Compile Error", 2),
    MEMORY_LIMIT_EXCEEDED("内存溢出", "Memory Limit Exceeded", 3),
    TIME_LIMIT_EXCEEDED("超时", "Time Limit Exceeded", 4),
    PRESENTATION_ERROR("展示错误", "Presentation Error", 5),
    WAITING("等待中", "Waiting", 6),
    OUTPUT_LIMIT_EXCEEDED("输出溢出", "Output Limit Exceeded", 7),
    DANGEROUS_OPERATION("危险操作", "Dangerous Operation", 8),
    RUNTIME_ERROR("运行错误", "Runtime Error", 9),
    SYSTEM_ERROR("系统错误", "System Error", 10);

    private final String text;

    private final String value;

    private final Integer code;

    JudgeInfoMessageEnum(String text, String value, Integer code) {
        this.text = text;
        this.value = value;
        this.code = code;
    }

    JudgeInfoMessageEnum(String text, String value) {
        this.text = text;
        this.value = value;
        this.code = null;
    }

    /**
     * 获取值列表
     *
     * @return
     */
    public static List<String> getValues() {
        return Arrays.stream(values()).map(item -> item.value).collect(Collectors.toList());
    }

    /**
     * 根据 value 获取枚举
     *
     * @param value
     * @return
     */
    public static JudgeInfoMessageEnum getEnumByValue(String value) {
        if (ObjectUtils.isEmpty(value)) {
            return null;
        }
        for (JudgeInfoMessageEnum anEnum : JudgeInfoMessageEnum.values()) {
            if (anEnum.value.equals(value)) {
                return anEnum;
            }
        }
        return null;
    }

    public String getValue() {
        return value;
    }

    public String getText() {
        return text;
    }

    public Integer getCode() {
        return code;
    }
}

package com.mistakenote.entity.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 错题类型
 */
@Getter
@AllArgsConstructor
public enum QuestionTypeEnum {
    CHOICE("CHOICE", "选择题"),

    JUDGEMENT("JUDGEMENT", "判断题"),

    FILL_BLANK("FILL_BLANK", "填空题"),

    CALCULATION("CALCULATION", "计算题"),

    SHORT_ANSWER("SHORT_ANSWER", "简答/解答题"),

    APPLICATION("APPLICATION", "应用题"),

    OTHER("OTHER", "其他"),
    ;
    private final String type;
    private final String desc;
}

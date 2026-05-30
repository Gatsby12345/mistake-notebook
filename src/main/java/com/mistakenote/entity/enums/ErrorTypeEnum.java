package com.mistakenote.entity.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 错题错误类型
 */
@Getter
@AllArgsConstructor
public enum ErrorTypeEnum {
    CARELESS("粗心大意"),
    CONCEPT_CONFUSION("概念混淆"),
    WRONG_METHOD("解题方法错误"),
    CALCULATION_ERROR("计算错误"),
    NO_IDEA("完全没有思路"),
    MISREAD_QUESTION("审题错误"),
    OTHER("其他");

    private final String displayName;
}

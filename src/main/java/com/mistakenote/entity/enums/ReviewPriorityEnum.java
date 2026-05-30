package com.mistakenote.entity.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 复习优先级
 */
@Getter
@AllArgsConstructor
public enum ReviewPriorityEnum {
    HIGH(3, "高优先级"),
    MEDIUM(2, "中优先级"),
    LOW(1, "低优先级");

    private final int weight;
    private final String displayName;
}

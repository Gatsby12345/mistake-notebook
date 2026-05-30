package com.mistakenote.entity.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 错题本分类 VO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CategoryVO {

    /**
     * 分类ID
     */
    private String id;

    /**
     * 分类名称
     */
    private String name;

    /**
     * 表情符号
     */
    private String emoji;

    /**
     * 颜色样式类
     */
    private String color;

    /**
     * 错题数量
     */
    private Integer problemCount;
}

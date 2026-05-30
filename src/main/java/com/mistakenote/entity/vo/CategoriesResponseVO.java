package com.mistakenote.entity.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 分类列表响应 VO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CategoriesResponseVO {

    /**
     * 分类列表
     */
    private List<CategoryVO> categories;

    /**
     * 分类总数
     */
    private Integer total;
}

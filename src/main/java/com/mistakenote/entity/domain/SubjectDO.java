package com.mistakenote.entity.domain;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 科目实体
 * <p>
 * 记录系统中已有的学科分类，用于首页快速查询科目列表
 *
 * @author mistake-note
 * @version 1.0.0
 */
@Data
public class SubjectDO {

    /**
     * 科目ID
     */
    private String id;

    /**
     * 学科名称，如：数学、物理
     */
    private String name;

    /**
     * 题目数量
     */
    private Integer problemCount;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;
}

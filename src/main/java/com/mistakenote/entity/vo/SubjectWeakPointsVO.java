package com.mistakenote.entity.vo;

import lombok.Data;

import java.util.List;

/**
 * 按学科分组的薄弱点分析结果
 * <p>
 * 将薄弱点按学科分类展示，便于学生按学科针对性复习
 *
 * @author mistake-note
 * @version 1.0.0
 * @see WeakPointAnalysisVO
 */
@Data
public class SubjectWeakPointsVO {

    /**
     * 学科名称，如数学、物理、化学
     */
    private String subject;

    /**
     * 该学科的薄弱点列表
     */
    private List<WeakPointAnalysisVO> weakPoints;

    /**
     * 该学科薄弱点总数
     */
    private Integer weakPointCount;

    /**
     * 该学科总错误次数
     */
    private Integer totalErrorCount;
}

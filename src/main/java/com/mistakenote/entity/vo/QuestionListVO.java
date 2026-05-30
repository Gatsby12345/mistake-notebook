package com.mistakenote.entity.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 错题列表展示 VO
 * <p>
 * 用于列表页展示，不包含完整题目内容，用知识点替代
 *
 * @author mistake-note
 * @version 1.0.0
 */
@Data
public class QuestionListVO {

    /**
     * 错题ID
     */
    private String id;

    /**
     * 知识点列表
     */
    private List<String> knowledgePoints;

    /**
     * 题型
     */
    private String type;

    /**
     * 来源
     */
    private String source;

    /**
     * 难度等级
     */
    private String difficulty;

    /**
     * 错误次数
     */
    private Integer errorCount;

    /**
     * 复习次数
     */
    private Integer reviewCount;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;
}

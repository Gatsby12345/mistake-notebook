package com.mistakenote.entity.domain;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class QuestionDO {

    /**
     * 错题ID
     */
    private String id;

    /**
     * 题目文本内容
     */
    private String questionText;

    /**
     * 题目图片URL
     */
    private String questionImage;

    /**
     * 正确答案
     */
    private String answer;

    /**
     * 答案解析
     */
    private String analysis;

    /**
     * 学科，如数学、物理、化学
     */
    private String subject;

    /**
     * 知识点列表，JSON字符串存储
     */
    private String knowledgePoints;

    /**
     * 题目类型
     */
    private String type;

    /**
     * 题目来源
     */
    private String source;

    /**
     * 难度等级
     */
    private String difficulty;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;
}

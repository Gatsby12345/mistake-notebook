package com.mistakenote.entity.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class QuestionDetailVO {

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
     * 学科
     */
    private String subject;

    /**
     * 知识点列表
     */
    private List<String> knowledgePoints;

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

    /**
     * 错误历史记录
     */
    private List<ErrorRecordVO> errorHistory;
}

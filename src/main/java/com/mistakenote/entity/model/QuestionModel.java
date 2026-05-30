package com.mistakenote.entity.model;

import com.mistakenote.entity.enums.QuestionTypeEnum;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 错题领域实体
 * <p>
 * 智能错题本的核心领域对象，包含题目内容、答案、解析、知识点标签
 * 以及历次错误记录
 * <p>
 * 领域行为：
 * - 记录错误：recordError(ErrorRecord)
 * - 计算错误次数：getErrorCount()
 * - 计算复习次数：getReviewCount()
 * - 检查知识点关联：hasKnowledgePoint(String)
 */
@Data
public class QuestionModel {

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
     * 知识点列表
     */
    private List<String> knowledgePoints;

    /**
     * 题目类型
     */
    private QuestionTypeEnum type;

    /**
     * 错误记录列表
     */
    private List<ErrorRecordModel> errors;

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

    public void recordError(ErrorRecordModel error) {
        if (this.errors == null) {
            this.errors = new ArrayList<>();
        }
        this.errors.add(error);
    }

    public int getErrorCount() {
        return errors != null ? errors.size() : 0;
    }

    public int getReviewCount() {
        if (errors == null) return 0;
        return (int) errors.stream().filter(ErrorRecordModel::isReviewed).count();
    }

    public boolean hasKnowledgePoint(String kp) {
        return knowledgePoints != null && knowledgePoints.contains(kp);
    }
}

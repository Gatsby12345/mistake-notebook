package com.mistakenote.entity.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 题目计数 DTO
 * <p>
 * 用于批量查询题目的错误次数、复习次数等统计数据
 *
 * @author mistake-note
 * @version 1.0.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QuestionCountDTO {

    /**
     * 题目ID
     */
    private String questionId;

    /**
     * 计数
     */
    private Integer count;
}

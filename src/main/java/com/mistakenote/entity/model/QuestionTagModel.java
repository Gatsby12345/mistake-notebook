package com.mistakenote.entity.model;

import lombok.Data;

import java.util.List;

@Data
public class QuestionTagModel {

    /**
     * 知识点列表，如["勾股定理", "化学平衡", "虚拟语气"]
     */
    private List<String> tags;

    /**
     * 学科，如"小学数学"、"初中数学"、"高中数学"
     */
    private String subject;

    /**
     * 难度等级：基础|中等|困难
     */
    private String difficulty;

    /**
     * 错误类型
     */
    private String error_type;

    /**
     * 错题类型
     */
    private String question_type;
}

package com.mistakenote.entity.param;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 按知识点搜索请求
 * <p>
 * 用于检索包含指定知识点的所有题目
 */
@Data
public class SearchByKnowledgePointParam {

    /**
     * 知识点标签，如 "二次函数"
     */
    @NotBlank(message = "知识点不能为空")
    private String kp;

    /**
     * 返回数量，默认 5
     */
    private Integer topK = 5;
}

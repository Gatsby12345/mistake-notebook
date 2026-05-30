package com.mistakenote.entity.param;

import lombok.Data;

/**
 * 查询变式题列表请求
 *
 * @author mistake-note
 * @version 1.0.0
 */
@Data
public class VariationListRequest {

    /**
     * 错题ID（与taskId二选一）
     */
    private String questionId;

    /**
     * 任务ID（与questionId二选一）
     */
    private String taskId;
}

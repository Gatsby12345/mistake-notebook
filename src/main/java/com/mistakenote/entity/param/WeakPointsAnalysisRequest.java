package com.mistakenote.entity.param;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 薄弱点分析请求参数
 * <p>
 * 用于按学科筛选薄弱点分析结果
 *
 * @author mistake-note
 * @version 1.0.0
 */
@Data
public class WeakPointsAnalysisRequest {

    /**
     * 学科代码，如 MATH、PHYSICS、CHEMISTRY，为空时分析所有学科
     */
    @NotBlank(message = "科目不能为空")
    private String subject;
}

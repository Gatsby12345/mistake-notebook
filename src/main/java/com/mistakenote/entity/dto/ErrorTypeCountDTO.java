package com.mistakenote.entity.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 错误类型统计 DTO
 * <p>
 * 用于按错误类型分组统计
 *
 * @author mistake-note
 * @version 1.0.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ErrorTypeCountDTO {

    /**
     * 错误类型
     */
    private String errorType;

    /**
     * 该类型的错误次数
     */
    private Integer count;
}

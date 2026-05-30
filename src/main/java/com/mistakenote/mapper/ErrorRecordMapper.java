package com.mistakenote.mapper;

import com.mistakenote.entity.domain.ErrorRecordDO;
import com.mistakenote.entity.dto.ErrorTypeCountDTO;
import com.mistakenote.entity.dto.QuestionCountDTO;

import java.util.List;

/**
 * 错误记录数据访问接口
 * <p>
 * 提供错误记录的增删改查操作
 *
 * @author mistake-note
 * @version 1.0.0
 */
public interface ErrorRecordMapper {

    /**
     * 根据ID查询错误记录
     *
     * @param id 错误记录唯一标识
     * @return 错误记录实体
     */
    ErrorRecordDO selectById(String id);

    /**
     * 按错题ID查询错误记录列表
     *
     * @param questionId 错题ID
     * @return 错误记录列表
     */
    List<ErrorRecordDO> selectByQuestionId(String questionId);

    /**
     * 插入错误记录
     *
     * @param entity 错误记录实体
     * @return 影响行数
     */
    int insert(ErrorRecordDO entity);

    /**
     * 更新错误记录
     *
     * @param entity 错误记录实体
     * @return 影响行数
     */
    int update(ErrorRecordDO entity);

    /**
     * 标记错误记录为已复习
     *
     * @param id 错误记录ID
     * @return 影响行数
     */
    int markAsReviewed(String id);

    /**
     * 删除错误记录
     *
     * @param id 错误记录ID
     * @return 影响行数
     */
    int deleteById(String id);

    /**
     * 统计错误记录总数
     *
     * @return 总数
     */
    long count();

    /**
     * 统计待复习的错误记录数
     *
     * @return 待复习数量
     */
    long countPending();

    /**
     * 按错误类型分组统计
     *
     * @return 错误类型统计列表
     */
    List<ErrorTypeCountDTO> countByErrorType();

    /**
     * 批量查询多个问题的错误次数
     *
     * @param questionIds 问题ID列表
     * @return 每个问题的错误次数列表
     */
    List<QuestionCountDTO> countErrorsByQuestionIds(List<String> questionIds);

    /**
     * 批量查询多个问题的复习次数
     *
     * @param questionIds 问题ID列表
     * @return 每个问题的复习次数列表
     */
    List<QuestionCountDTO> countReviewsByQuestionIds(List<String> questionIds);

    /**
     * 批量查询多个题目的错误记录
     *
     * @param questionIds 题目ID列表
     * @return 错误记录列表
     */
    List<ErrorRecordDO> selectByQuestionIds(List<String> questionIds);

    /**
     * 批量标记指定题目的错误记录为已复习
     *
     * @param questionId 题目ID
     * @return 影响行数
     */
    int markAsReviewedByQuestionId(String questionId);
}

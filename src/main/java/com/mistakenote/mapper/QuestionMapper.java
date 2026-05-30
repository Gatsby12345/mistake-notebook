package com.mistakenote.mapper;

import com.mistakenote.entity.domain.QuestionDO;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 错题数据访问接口
 * <p>
 * 提供错题的增删改查操作
 *
 * @author mistake-note
 * @version 1.0.0
 */
public interface QuestionMapper {

    /**
     * 根据ID查询错题
     *
     * @param id 错题唯一标识
     * @return 错题实体，不存在时返回 null
     */
    QuestionDO selectById(String id);

    /**
     * 根据题目文本查询错题（用于幂等性检查）
     *
     * @param questionText 题目文本内容
     * @return 错题实体，不存在时返回 null
     */
    QuestionDO selectByQuestionText(String questionText);

    /**
     * 查询所有错题
     *
     * @return 错题列表
     */
    List<QuestionDO> selectAll();

    /**
     * 按学科查询错题
     *
     * @param subject 学科代码
     * @return 错题列表
     */
    List<QuestionDO> selectBySubject(String subject);

    /**
     * 分页查询错题（支持学科筛选，subject 为 null 时查询全部）
     */
    List<QuestionDO> selectPaged(@Param("subject") String subject,
                                 @Param("offset") int offset,
                                 @Param("limit") int limit);

    /**
     * 统计错题数量（支持学科筛选，subject 为 null 时统计全部）
     */
    long countBySubjectOrAll(@Param("subject") String subject);

    /**
     * 查询有未复习错误记录的错题
     *
     * @return 未复习错题列表
     */
    List<QuestionDO> selectUnreviewedQuestions();

    /**
     * 插入错题
     *
     * @param entity 错题实体
     * @return 影响行数
     */
    int insert(QuestionDO entity);

    /**
     * 更新错题
     *
     * @param entity 错题实体
     * @return 影响行数
     */
    int update(QuestionDO entity);

    /**
     * 根据ID删除错题
     *
     * @param id 错题唯一标识
     * @return 影响行数
     */
    int deleteById(String id);

    /**
     * 统计错题总数
     *
     * @return 错题总数
     */
    long count();

    /**
     * 根据ID列表批量查询错题
     *
     * @param ids 错题ID列表
     * @return 错题列表
     */
    List<QuestionDO> selectByIds(List<String> ids);
}

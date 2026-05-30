package com.mistakenote.mapper;

import com.mistakenote.entity.domain.VariationDO;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 变式题数据访问接口
 * <p>
 * 提供变式题的增删改查操作
 *
 * @author mistake-note
 * @version 1.0.0
 */
public interface VariationMapper {

    /**
     * 根据ID查询变式题
     *
     * @param id 变式题ID
     * @return 变式题实体，不存在时返回 null
     */
    VariationDO selectById(String id);

    /**
     * 根据任务ID查询变式题列表
     *
     * @param taskId 任务ID
     * @return 变式题列表
     */
    List<VariationDO> selectByTaskId(String taskId);

    /**
     * 根据错题ID查询变式题列表
     *
     * @param questionId 错题ID
     * @return 变式题列表
     */
    List<VariationDO> selectByQuestionId(String questionId);

    /**
     * 根据错题ID查询最新的变式题列表（按创建时间倒序）
     *
     * @param questionId 错题ID
     * @param limit      限制数量
     * @return 变式题列表
     */
    List<VariationDO> selectLatestByQuestionId(@Param("questionId") String questionId,
                                                @Param("limit") Integer limit);

    /**
     * 插入变式题
     *
     * @param entity 变式题实体
     * @return 影响行数
     */
    int insert(VariationDO entity);

    /**
     * 根据ID删除变式题
     *
     * @param id 变式题ID
     * @return 影响行数
     */
    int deleteById(String id);

    /**
     * 分页查询变式题列表（关联错题信息）
     *
     * @param subject 学科名称（可选）
     * @param offset  偏移量
     * @param size    每页大小
     * @return 变式题列表
     */
    List<VariationDO> selectPaged(@Param("subject") String subject,
                                  @Param("offset") Integer offset,
                                  @Param("size") Integer size);

    /**
     * 查询变式题总数
     *
     * @param subject 学科名称（可选）
     * @return 总数
     */
    long countBySubject(@Param("subject") String subject);
}

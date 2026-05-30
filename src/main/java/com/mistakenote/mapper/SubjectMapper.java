package com.mistakenote.mapper;

import com.mistakenote.entity.domain.SubjectDO;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 科目数据访问接口
 * <p>
 * 提供科目的增删改查操作
 *
 * @author mistake-note
 * @version 1.0.0
 */
public interface SubjectMapper {

    /**
     * 查询所有科目
     *
     * @return 科目列表，按题目数量降序排列
     */
    List<SubjectDO> selectAll();

    /**
     * 根据名称查询科目
     *
     * @param name 学科名称
     * @return 科目实体，不存在时返回 null
     */
    SubjectDO selectByName(@Param("name") String name);

    /**
     * 插入新科目
     *
     * @param entity 科目实体
     * @return 影响行数
     */
    int insert(SubjectDO entity);

    /**
     * 更新科目
     *
     * @param entity 科目实体
     * @return 影响行数
     */
    int update(SubjectDO entity);

    /**
     * 根据ID删除科目
     *
     * @param id 科目ID
     * @return 影响行数
     */
    int deleteById(String id);

    /**
     * 题目数量加1
     *
     * @param name 学科名称
     * @return 影响行数
     */
    int incrementProblemCount(@Param("name") String name);

    /**
     * 题目数量减1
     *
     * @param name 学科名称
     */
    void decrementProblemCount(@Param("name") String name);

    /**
     * 统计科目总数
     *
     * @return 科目总数
     */
    long count();
}

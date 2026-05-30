package com.mistakenote.mapper;

import com.mistakenote.entity.domain.WeakPointAnalysisDO;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 薄弱点分析结果数据访问接口
 * <p>
 * 提供薄弱点分析结果的查询和持久化操作
 *
 * @author mistake-note
 * @version 1.0.0
 */
public interface WeakPointAnalysisMapper {

    /**
     * 按学科查询薄弱点分析结果
     *
     * @param subject 学科名称，如数学、物理，为 null 时查询所有学科
     * @return 薄弱点分析列表，按错误次数降序
     */
    List<WeakPointAnalysisDO> selectBySubject(@Param("subject") String subject);

    /**
     * 插入薄弱点分析结果
     *
     * @param entity 薄弱点分析实体
     * @return 影响行数
     */
    int insert(WeakPointAnalysisDO entity);

    /**
     * 更新薄弱点分析结果
     *
     * @param entity 薄弱点分析实体
     * @return 影响行数
     */
    int update(WeakPointAnalysisDO entity);

    /**
     * 根据学科删除薄弱点分析结果
     *
     * @param subject 学科名称
     */
    void deleteBySubject(String subject);

    /**
     * 批量插入或更新薄弱点分析结果
     *
     * @param entities 薄弱点分析实体列表
     */
    void batchInsertOrUpdate(@Param("list") List<WeakPointAnalysisDO> entities);
}

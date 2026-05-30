package com.mistakenote.mapper;

import com.mistakenote.entity.domain.VariationTaskDO;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 变式题生成任务数据访问接口
 * <p>
 * 提供变式题生成任务的增删改查操作
 *
 * @author mistake-note
 * @version 1.0.0
 */
public interface VariationTaskMapper {

    /**
     * 根据ID查询任务
     *
     * @param id 任务ID
     * @return 任务实体，不存在时返回 null
     */
    VariationTaskDO selectById(String id);

    /**
     * 根据错题ID查询进行中的任务（用于幂等检查）
     *
     * @param questionId 错题ID
     * @return 进行中的任务，不存在时返回 null
     */
    VariationTaskDO selectRunningTaskByQuestionId(String questionId);

    /**
     * 查询某错题的所有任务
     *
     * @param questionId 错题ID
     * @return 任务列表
     */
    List<VariationTaskDO> selectByQuestionId(String questionId);

    /**
     * 插入任务
     *
     * @param entity 任务实体
     * @return 影响行数
     */
    int insert(VariationTaskDO entity);

    /**
     * 更新任务为运行中
     *
     * @param id      任务ID
     * @param message 状态描述
     */
    void updateToRunning(@Param("id") String id, @Param("message") String message);

    /**
     * 更新任务为完成
     *
     * @param id          任务ID
     * @param resultCount 实际生成数量
     * @param message     状态描述
     */
    void updateToCompleted(@Param("id") String id,
                           @Param("resultCount") Integer resultCount,
                           @Param("message") String message);

    /**
     * 更新任务为失败
     *
     * @param id       任务ID
     * @param errorMsg 错误信息
     * @param message  状态描述
     */
    void updateToFailed(@Param("id") String id,
                        @Param("errorMsg") String errorMsg,
                        @Param("message") String message);

    /**
     * 根据ID删除任务
     *
     * @param id 任务ID
     * @return 影响行数
     */
    int deleteById(String id);

    /**
     * 根据批量任务ID查询所有子任务
     *
     * @param batchId 批量任务ID
     * @return 任务列表
     */
    List<VariationTaskDO> selectByBatchId(String batchId);
}

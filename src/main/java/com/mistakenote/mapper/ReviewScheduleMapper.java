package com.mistakenote.mapper;

import com.mistakenote.entity.domain.ReviewScheduleDO;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 复习计划数据访问接口
 * <p>
 * 提供复习计划的增删改查操作
 *
 * @author mistake-note
 * @version 1.0.0
 */
public interface ReviewScheduleMapper {

    /**
     * 根据ID查询复习计划
     *
     * @param id 复习计划唯一标识
     * @return 复习计划实体
     */
    ReviewScheduleDO selectById(String id);

    /**
     * 按错题ID查询复习计划列表
     *
     * @param questionId 错题ID
     * @return 复习计划列表
     */
    List<ReviewScheduleDO> selectByQuestionId(String questionId);

    /**
     * 查询待复习的计划
     *
     * @param now 当前时间
     * @return 待复习计划列表
     */
    List<ReviewScheduleDO> selectPendingSchedules(LocalDateTime now);

    /**
     * 按日期范围查询复习计划
     *
     * @param start 开始时间
     * @param end   结束时间
     * @return 复习计划列表
     */
    List<ReviewScheduleDO> selectByDateRange(@Param("start") LocalDateTime start,
                                              @Param("end") LocalDateTime end);

    /**
     * 插入复习计划
     *
     * @param entity 复习计划实体
     * @return 影响行数
     */
    int insert(ReviewScheduleDO entity);

    /**
     * 更新复习计划
     *
     * @param entity 复习计划实体
     * @return 影响行数
     */
    int update(ReviewScheduleDO entity);

    /**
     * 标记复习计划为已完成
     *
     * @param id  计划ID
     * @param now 完成时间
     */
    void markAsCompleted(@Param("id") String id, @Param("now") LocalDateTime now);

    /**
     * 删除复习计划
     *
     * @param id 计划ID
     * @return 影响行数
     */
    int deleteById(String id);

    /**
     * 统计复习计划总数
     *
     * @return 总数
     */
    long count();

    /**
     * 统计今日待复习数量
     * 计划复习时间 <= 当前时间 且 未完成的复习计划
     */
    long countTodayPending(@Param("now") LocalDateTime now);

    /**
     * 插入每日任务锁记录
     * <p>
     * 用于集群环境下防止定时任务重复执行。
     * 表 daily_task_lock 有唯一约束 (task_date, task_name)，
     * 插入成功表示获得锁，插入失败（唯一约束冲突）表示锁已被占用。
     *
     * @param taskDate 任务日期（yyyy-MM-dd）
     * @param taskName 任务名称
     */
    void insertDailyTaskLock(@Param("taskDate") String taskDate,
                             @Param("taskName") String taskName);
}

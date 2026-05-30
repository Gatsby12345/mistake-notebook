package com.mistakenote.service;

import com.mistakenote.common.BatchQueryUtil;
import com.mistakenote.common.RepositoryHelper;
import com.mistakenote.exception.BusinessException;
import com.mistakenote.entity.domain.QuestionDO;
import com.mistakenote.entity.domain.ReviewScheduleDO;
import com.mistakenote.entity.param.UpdateReviewStatusParam;
import com.mistakenote.entity.vo.ReviewScheduleVO;
import com.mistakenote.mapper.ErrorRecordMapper;
import com.mistakenote.mapper.QuestionMapper;
import com.mistakenote.mapper.ReviewScheduleMapper;
import com.mistakenote.service.tx.ReviewScheduleTxService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 复习计划应用服务
 * <p>
 * 提供基于艾宾浩斯遗忘曲线的复习计划管理
 *
 * @author mistake-note
 * @version 1.0.0
 */
@Slf4j
@Service
public class ReviewAppService {

    // 本地锁，用于防止单实例内的定时任务重入（集群环境需配合数据库唯一约束）
    private final ConcurrentHashMap<String, Object> taskLocks = new ConcurrentHashMap<>();

    @Resource
    private ReviewScheduleMapper reviewScheduleMapper;

    @Resource
    private QuestionMapper questionMapper;

    @Resource
    private ErrorRecordMapper errorRecordMapper;

    @Resource
    private ReviewScheduleTxService reviewScheduleTxService;

    /**
     * 获取今日复习计划
     *
     * @param subject 学科代码（可选）
     * @return 今日复习计划列表
     */
    public List<ReviewScheduleVO> getTodaySchedule(String subject) {
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        LocalDateTime startOfDay = now.toLocalDate().atStartOfDay();
        LocalDateTime endOfDay = startOfDay.plusDays(1);

        List<ReviewScheduleDO> entities = reviewScheduleMapper.selectByDateRange(startOfDay, endOfDay);

        // 批量查询题目信息，避免 N+1 问题
        Map<String, QuestionDO> questionMap = batchQueryQuestions(entities);

        return entities.stream()
                .map(e -> toReviewScheduleResponse(e, questionMap.get(e.getQuestionId())))
                .filter(vo -> subject == null || subject.equals(vo.getSubject()))
                .toList();
    }

    /**
     * 获取待复习计划
     *
     * @param subject 学科代码（可选）
     * @return 待复习计划列表
     */
    public List<ReviewScheduleVO> getPendingSchedules(String subject) {
        List<ReviewScheduleDO> entities = reviewScheduleMapper.selectPendingSchedules(LocalDateTime.now(ZoneOffset.UTC));

        // 批量查询题目信息，避免 N+1 问题
        Map<String, QuestionDO> questionMap = batchQueryQuestions(entities);

        return entities.stream()
                .map(e -> toReviewScheduleResponse(e, questionMap.get(e.getQuestionId())))
                .filter(vo -> subject == null || subject.equals(vo.getSubject()))
                .toList();
    }

    /**
     * 更新复习状态
     * <p>
     * 处理流程：
     * 1. 查询复习计划是否存在
     * 2. 标记复习计划为已完成
     * 3. 将关联的错误记录标记为已复习
     * 4. 如果回答正确，创建下次复习计划
     *
     * @param request 更新请求，包含计划ID和是否正确
     * @throws RuntimeException 复习计划不存在时抛出
     */
    @Transactional
    public void updateReviewStatus(UpdateReviewStatusParam request) {
        ReviewScheduleDO schedule = RepositoryHelper.findByIdOrThrow(
                reviewScheduleMapper::selectById, request.getScheduleId(), "复习计划");

        // 标记为已完成
        reviewScheduleMapper.markAsCompleted(schedule.getId(), LocalDateTime.now(ZoneOffset.UTC));

        // 将该题目关联的未复习错误记录批量标记为已复习
        String questionId = schedule.getQuestionId();
        int updatedCount = errorRecordMapper.markAsReviewedByQuestionId(questionId);
        log.debug("批量标记错误记录为已复习: questionId={}, updatedCount={}", questionId, updatedCount);

        // 如果回答正确，创建下次复习计划（通过独立的事务服务确保事务生效）
        if (Boolean.TRUE.equals(request.getIsCorrect())) {
            reviewScheduleTxService.createReviewSchedule(schedule.getQuestionId());
        }
    }

    /**
     * 定时生成复习计划（每天凌晨2点）
     * <p>
     * 使用数据库唯一约束防止集群重复创建：
     * - 先插入一条今日任务的标记记录（带唯一约束）
     * - 插入成功才执行计划生成，插入失败说明其他实例已在执行
     * <p>
     * 事务控制：
     * - 本方法不在事务中（避免长事务占用连接）
     * - 每个 createReviewSchedule 调用独立事务
     */
    @Scheduled(cron = "0 0 2 * * ?")
    public void generateDailySchedules() {
        String today = LocalDate.now(ZoneOffset.UTC).toString();
        Object lock = taskLocks.computeIfAbsent(today, k -> new Object());

        synchronized (lock) {
            try {
                // 使用数据库唯一约束防止集群重复执行
                if (!acquireDailyTaskLock(today)) {
                    log.info("今日复习计划已被其他实例创建，跳过执行");
                    return;
                }

                log.info("开始生成每日复习计划");

                // 获取所有未复习的错误记录对应的题目
                List<QuestionDO> unreviewed = questionMapper.selectUnreviewedQuestions();
                int createdCount = 0;
                int skippedCount = 0;

                for (QuestionDO entity : unreviewed) {
                    try {
                        // 检查是否已有待复习计划（数据库层面再次检查）
                        List<ReviewScheduleDO> existing = reviewScheduleMapper.selectByQuestionId(entity.getId());
                        boolean hasPending = existing.stream()
                                .anyMatch(s -> s.getIsCompleted() != null && s.getIsCompleted() == 0);

                        if (!hasPending) {
                            reviewScheduleTxService.createReviewSchedule(entity.getId());
                            createdCount++;
                        } else {
                            skippedCount++;
                        }
                    } catch (Exception e) {
                        log.error("为题目 {} 创建复习计划失败", entity.getId(), e);
                        // 继续处理下一个题目
                    }
                }

                log.info("复习计划生成完成，创建: {}, 跳过: {}", createdCount, skippedCount);
            } finally {
                // 清理锁
                taskLocks.remove(today);
            }
        }
    }

    /**
     * 尝试获取每日任务的分布式锁
     * <p>
     * 通过向 daily_task_lock 表插入带唯一约束的记录来实现：
     * - 插入成功：获得锁，返回 true
     * - 插入失败（唯一约束冲突）：已有其他实例在执行，返回 false
     *
     * @param taskDate 任务日期（yyyy-MM-dd 格式）
     * @return 是否成功获得锁
     */
    private boolean acquireDailyTaskLock(String taskDate) {
        try {
            reviewScheduleMapper.insertDailyTaskLock(taskDate, "generateDailySchedules");
            return true;
        } catch (Exception e) {
            // 唯一约束冲突或其他异常，说明锁已被占用
            log.debug("获取每日任务锁失败，任务日期: {}", taskDate);
            return false;
        }
    }

    private ReviewScheduleVO toReviewScheduleResponse(ReviewScheduleDO entity, QuestionDO question) {
        ReviewScheduleVO response = new ReviewScheduleVO();
        response.setId(entity.getId());
        response.setQuestionId(entity.getQuestionId());
        response.setScheduledTime(entity.getScheduledTime());
        response.setPriority(entity.getPriority());
        response.setReason(entity.getReason());
        response.setIsCompleted(entity.getIsCompleted() != null && entity.getIsCompleted() == 1);
        response.setCompletedTime(entity.getCompletedTime());

        // 填充题目信息
        if (question != null) {
            response.setQuestionText(question.getQuestionText());
            response.setSubject(question.getSubject());
        }

        return response;
    }

    /**
     * 批量查询题目信息
     * <p>
     * 使用 BatchQueryUtil 避免 N+1 查询问题
     *
     * @param schedules 复习计划列表
     * @return 题目 ID -> 题目实体的映射
     */
    private Map<String, QuestionDO> batchQueryQuestions(List<ReviewScheduleDO> schedules) {
        List<String> questionIds = BatchQueryUtil.extractIds(schedules, ReviewScheduleDO::getQuestionId);
        return BatchQueryUtil.toMap(
                questionIds,
                questionMapper::selectByIds,
                QuestionDO::getId
        );
    }
}

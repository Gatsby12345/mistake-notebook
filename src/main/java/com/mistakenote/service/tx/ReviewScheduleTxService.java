package com.mistakenote.service.tx;

import com.mistakenote.common.RepositoryHelper;
import com.mistakenote.entity.converter.QuestionConverter;
import com.mistakenote.entity.domain.ErrorRecordDO;
import com.mistakenote.entity.domain.QuestionDO;
import com.mistakenote.entity.domain.ReviewScheduleDO;
import com.mistakenote.entity.enums.ReviewPriorityEnum;
import com.mistakenote.entity.model.ErrorRecordModel;
import com.mistakenote.entity.model.QuestionModel;
import com.mistakenote.infrastructure.algorithm.AlgorithmService;
import com.mistakenote.mapper.ErrorRecordMapper;
import com.mistakenote.mapper.QuestionMapper;
import com.mistakenote.mapper.ReviewScheduleMapper;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * 复习计划事务服务
 * <p>
 * 专门处理复习计划相关的事务操作
 *
 * @author mistake-note
 * @version 1.0.0
 */
@Slf4j
@Service
public class ReviewScheduleTxService {

    @Resource
    private ReviewScheduleMapper reviewScheduleMapper;

    @Resource
    private QuestionMapper questionMapper;

    @Resource
    private ErrorRecordMapper errorRecordMapper;

    @Resource
    private QuestionConverter converter;

    @Resource
    private AlgorithmService algorithmService;

    /**
     * 创建复习计划
     * <p>
     * 处理流程：
     * 1. 查询题目和关联的错误记录
     * 2. 计算错误次数和复习次数
     * 3. 使用算法计算下次复习时间
     * 4. 计算复习优先级
     * 5. 保存复习计划
     *
     * @param questionId 题目 ID
     * @throws RuntimeException 题目不存在时抛出
     */
    @Transactional
    public void createReviewSchedule(String questionId) {
        QuestionDO entity = RepositoryHelper.findByIdOrThrow(
                questionMapper::selectById, questionId, "题目");

        List<ErrorRecordDO> errorEntities = errorRecordMapper.selectByQuestionId(questionId);
        List<ErrorRecordModel> errors = errorEntities.stream()
                .map(converter::toDomain)
                .toList();

        QuestionModel questionModel = converter.toDomain(entity, errors);

        // 计算下次复习时间
        int errorCount = questionModel.getErrorCount();
        int reviewCount = questionModel.getReviewCount();

        LocalDateTime nextReviewTime = algorithmService.calculateNextReview(errorCount, reviewCount);
        ReviewPriorityEnum priority = algorithmService.calculatePriority(questionModel);

        ReviewScheduleDO schedule = new ReviewScheduleDO();
        schedule.setId(UUID.randomUUID().toString());
        schedule.setQuestionId(questionId);
        schedule.setScheduledTime(nextReviewTime);
        schedule.setPriority(priority.name());
        schedule.setReason(String.format("错误%d次，已复习%d次", errorCount, reviewCount));
        schedule.setIsCompleted(0);

        reviewScheduleMapper.insert(schedule);
    }
}

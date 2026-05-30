package com.mistakenote.service.tx;

import com.mistakenote.entity.converter.QuestionConverter;
import com.mistakenote.entity.domain.QuestionDO;
import com.mistakenote.entity.enums.ErrorTypeEnum;
import com.mistakenote.entity.model.ErrorRecordModel;
import com.mistakenote.entity.model.QuestionModel;
import com.mistakenote.entity.vo.QuestionDetailVO;
import com.mistakenote.exception.BusinessException;
import com.mistakenote.infrastructure.ai.AiServiceClient;
import com.mistakenote.infrastructure.rag.RagService;
import com.mistakenote.mapper.ErrorRecordMapper;
import com.mistakenote.mapper.QuestionMapper;
import com.mistakenote.service.QuestionStreamService;
import com.mistakenote.service.SubjectService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * 错题事务性操作服务
 * <p>
 * 专门处理需要事务控制的操作，避免同类自调用导致事务失效
 *
 * @author mistake-note
 * @version 1.0.0
 * @see QuestionStreamService
 */
@Slf4j
@Service
public class QuestionTxService {

    @Resource
    private QuestionMapper questionMapper;

    @Resource
    private ErrorRecordMapper errorRecordMapper;

    @Resource
    private QuestionConverter converter;

    @Resource
    private RagService ragService;

    @Resource
    private AiServiceClient aiService;

    @Resource
    private ApplicationEventPublisher eventPublisher;

    @Resource
    private SubjectService subjectService;

    /**
     * 错题索引事件 - 用于事务提交后异步建立向量索引
     */
    public record QuestionIndexedEvent(String questionId, QuestionModel questionModel) {
    }

    /**
     * 事务性保存题目数据
     * <p>
     * 1. 幂等性检查：检查是否已存在相同内容的题目
     * 2. 保存题目到数据库
     * 3. 记录错误信息
     * 4. 维护科目表（自动创建新科目或更新题目数量）
     * 5. 向量索引操作在事务提交后通过事件异步执行，保证最终一致性
     *
     * @param questionModel 错题对象
     * @param wrongAnswer   错误答案
     * @param errorType     错误类型
     * @return 错题详情VO
     * @throws BusinessException 已存在相同内容题目时抛出
     */
    @Transactional(rollbackFor = Exception.class)
    public QuestionDetailVO saveQuestionTransactional(QuestionModel questionModel, String wrongAnswer, String errorType) {
        // 幂等性检查：基于题目文本内容检查是否已存在
        String questionText = questionModel.getQuestionText();
        if (questionText != null && !questionText.isEmpty()) {
            QuestionDO existingQuestion = questionMapper.selectByQuestionText(questionText);
            if (existingQuestion != null) {
                log.warn("题目内容已存在，拒绝重复录入: questionText={}",
                        questionText.substring(0, Math.min(50, questionText.length())));
                throw new BusinessException("题目已存在，请勿重复录入");
            }
        }

        QuestionDO entity = converter.toDO(questionModel);
        questionMapper.insert(entity);
        questionModel.setId(entity.getId());

        recordError(entity.getId(), wrongAnswer, "图片录入时记录的错误", "", errorType);

        // 维护科目表：确保科目存在并增加题目数量
        String subjectName = questionModel.getSubject();
        if (subjectName != null && !subjectName.isEmpty()) {
            subjectService.ensureSubjectExists(subjectName);
            subjectService.incrementProblemCount(subjectName);
        }

        // 发布事件，在事务提交后异步建立索引
        // 这样可以避免：1) 索引失败导致事务回滚 2) 事务回滚但索引已建立的数据不一致
        eventPublisher.publishEvent(new QuestionIndexedEvent(entity.getId(), questionModel));

        return converter.toDetailVO(questionModel);
    }

    /**
     * 事务提交后建立向量索引
     * <p>
     * 使用@TransactionalEventListener确保在事务成功提交后才执行，
     * 如果事务回滚则不会触发，保证数据一致性
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleQuestionIndexedEvent(QuestionIndexedEvent event) {
        try {
            log.info("事务提交后开始建立向量索引，题目ID: {}", event.questionId());
            ragService.indexQuestion(event.questionModel());
            log.info("向量索引建立成功，题目ID: {}", event.questionId());
        } catch (Exception e) {
            // 索引失败不影响主数据，记录日志供后续补偿处理
            log.error("向量索引建立失败，题目ID: {}，需要手动补偿", event.questionId(), e);
        }
    }

    /**
     * 事务性记录已存在题目的错误
     *
     * @param questionId  错题ID
     * @param text        题目文本
     * @param wrongAnswer 错误答案
     */
    @Transactional(rollbackFor = Exception.class)
    public void recordErrorForExistingTransactional(String questionId, String text, String wrongAnswer) {
        try {
            ErrorTypeEnum type = (wrongAnswer != null && !wrongAnswer.isEmpty())
                    ? aiService.classifyError(text, wrongAnswer, "重复题目录入")
                    : ErrorTypeEnum.OTHER;
            recordError(questionId, wrongAnswer != null ? wrongAnswer : "",
                    "重复题目录入时记录的错误", "", type.getDisplayName());
        } catch (Exception e) {
            log.error("记录错误失败: {}", questionId, e);
            // 抛出异常使事务回滚
            throw new RuntimeException("记录错误失败", e);
        }
    }

    /**
     * 记录错误
     *
     * @param questionId  错题ID
     * @param wrongAnswer 错误答案
     * @param reason      错误原因
     * @param note        用户备注
     * @param errorType   错误类型
     */
    private void recordError(String questionId, String wrongAnswer,
                             String reason, String note, String errorType) {
        ErrorRecordModel error = new ErrorRecordModel();
        error.setQuestionId(questionId);
        error.setWrongAnswer(wrongAnswer);
        error.setErrorReason(reason);
        error.setUserNote(note);
        error.setErrorType(errorType);
        errorRecordMapper.insert(converter.toDO(error));
    }
}

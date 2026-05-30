package com.mistakenote.service.impl;

import com.mistakenote.common.BatchQueryUtil;
import com.mistakenote.common.PageUtils;
import com.mistakenote.common.RepositoryHelper;
import com.mistakenote.entity.converter.QuestionConverter;
import com.mistakenote.entity.domain.ErrorRecordDO;
import com.mistakenote.entity.domain.QuestionDO;
import com.mistakenote.entity.dto.QuestionCountDTO;
import com.mistakenote.entity.model.QuestionModel;
import com.mistakenote.exception.BusinessException;
import com.mistakenote.entity.param.PageQueryRequest;
import com.mistakenote.entity.vo.PageResult;
import com.mistakenote.entity.vo.QuestionDetailVO;
import com.mistakenote.entity.vo.QuestionListVO;
import com.mistakenote.infrastructure.rag.RagService;
import com.mistakenote.infrastructure.storage.StorageService;
import com.mistakenote.mapper.ErrorRecordMapper;
import com.mistakenote.mapper.QuestionMapper;
import com.mistakenote.mapper.SubjectMapper;
import com.mistakenote.service.QuestionService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 错题服务实现
 * <p>
 * 负责错题业务逻辑：
 * - 错题查询（详情、分页列表）
 * - 错题删除（级联删除关联数据）
 * - 批量统计（错误次数、复习次数聚合查询）
 *
 * @author mistake-note
 * @version 1.0.0
 * @see QuestionService
 */
@Slf4j
@Service
public class QuestionServiceImpl implements QuestionService {

    @Resource
    private QuestionMapper questionMapper;

    @Resource
    private ErrorRecordMapper errorRecordMapper;

    @Resource
    private QuestionConverter converter;

    @Resource
    private RagService ragService;

    @Resource
    private SubjectMapper subjectMapper;

    @Resource
    private StorageService storageService;

    /**
     * 获取错题详情
     * <p>
     * 1. 根据ID查询错题实体
     * 2. 查询关联的错误记录列表
     * 3. 转换为详情VO返回
     *
     * @param id 错题唯一标识
     * @return 错题详细信息，包含历次错误记录
     * @throws RuntimeException 错题不存在时抛出
     */
    @Override
    public QuestionDetailVO get(String id) {
        QuestionDO entity = RepositoryHelper.findByIdOrThrow(
                questionMapper::selectById, id, "题目");
        return convertToVO(entity);
    }

    /**
     * 获取错题列表（分页）
     * <p>
     * 查询流程：
     * 1. 计算分页偏移量
     * 2. 查询问题列表（支持学科筛选）
     * 3. 批量查询各题的错误次数
     * 4. 批量查询各题的复习次数
     * 5. 组装分页结果
     *
     * @param request 分页查询请求，包含学科、页码、每页大小
     * @return 分页结果，包含错题列表和总数
     */
    @Override
    public PageResult<QuestionListVO> list(PageQueryRequest request) {
        String subject = request.getSubject();
        int page = PageUtils.normalizePage(request.getPage());
        int size = PageUtils.normalizeSize(request.getSize());
        int offset = PageUtils.calculateOffset(page, size);

        // 1. 查询问题列表
        List<QuestionDO> entities = questionMapper.selectPaged(subject, offset, size);
        long total = questionMapper.countBySubjectOrAll(subject);

        if (entities.isEmpty()) {
            return PageResult.of(List.of(), total, page, size);
        }

        // 2. 收集所有 questionId
        List<String> questionIds = entities.stream()
                .map(QuestionDO::getId)
                .toList();

        // 3. 批量查询 errorCount 和 reviewCount
        Map<String, Integer> errorCounts = batchQueryErrorCounts(questionIds);
        Map<String, Integer> reviewCounts = batchQueryReviewCounts(questionIds);

        // 4. 组装结果
        List<QuestionListVO> list = entities.stream()
                .map(e -> converter.toListVO(
                        e,
                        errorCounts.getOrDefault(e.getId(), 0),
                        reviewCounts.getOrDefault(e.getId(), 0)))
                .toList();

        return PageResult.of(list, total, page, size);
    }

    /**
     * 批量查询错误次数
     */
    private Map<String, Integer> batchQueryErrorCounts(List<String> questionIds) {
        return BatchQueryUtil.toMap(
                        questionIds,
                        errorRecordMapper::countErrorsByQuestionIds,
                        QuestionCountDTO::getQuestionId,
                        dto -> dto.getQuestionId() != null && dto.getCount() != null
                ).entrySet().stream()
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        e -> e.getValue().getCount(),
                        (a, b) -> a));
    }

    /**
     * 批量查询复习次数
     */
    private Map<String, Integer> batchQueryReviewCounts(List<String> questionIds) {
        return BatchQueryUtil.toMap(
                        questionIds,
                        errorRecordMapper::countReviewsByQuestionIds,
                        QuestionCountDTO::getQuestionId,
                        dto -> dto.getQuestionId() != null && dto.getCount() != null
                ).entrySet().stream()
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        e -> e.getValue().getCount(),
                        (a, b) -> a));
    }

    /**
     * 删除错题
     * <p>
     * 级联删除流程：
     * 1. 删除向量索引
     * 2. 删除错题记录
     * <p>
     * 错误记录和复习计划由数据库外级联删除
     *
     * @param id 错题唯一标识
     */
    @Override
    @Transactional
    public void delete(String id) {
        // 先检查题目是否存在
        RepositoryHelper.findByIdOrThrow(questionMapper::selectById, id, "题目");
        // 查询题目获取学科信息（用于减少计数）
        QuestionDO questionDO = questionMapper.selectById(id);
        // 先删除数据库记录（在事务中），确保数据一致性
        questionMapper.deleteById(id);
        subjectMapper.decrementProblemCount(questionDO.getSubject());
        // 后删除向量索引（非事务操作），即使失败也不影响数据库回滚
        try {
            ragService.deleteIndex(id);
        } catch (Exception e) {
            log.warn("删除向量索引失败，题目ID: {}，需要手动清理", id, e);
        }
    }

    private QuestionDetailVO convertToVO(QuestionDO entity) {
        List<ErrorRecordDO> errors = errorRecordMapper.selectByQuestionId(entity.getId());
        QuestionModel q = converter.toDomain(entity, errors.stream()
                .map(converter::toDomain)
                .toList());
        return converter.toDetailVO(q);
    }

    /**
     * 加载图片
     * <p>
     * 根据相对路径获取存储的图片文件内容
     *
     * @param path 图片相对路径
     * @return 图片二进制内容
     */
    @Override
    public byte[] loadImage(String path) {
        return storageService.load(path);
    }

}

package com.mistakenote.service.tx;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mistakenote.common.JsonUtils;
import com.mistakenote.entity.domain.WeakPointAnalysisDO;
import com.mistakenote.entity.vo.SubjectWeakPointsVO;
import com.mistakenote.entity.vo.WeakPointAnalysisVO;
import com.mistakenote.mapper.WeakPointAnalysisMapper;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * 薄弱点分析事务服务
 * <p>
 * 专门处理薄弱点分析相关的事务操作
 *
 * @author mistake-note
 * @version 1.0.0
 */
@Slf4j
@Service
public class WeakPointAnalysisTxService {

    @Resource
    private WeakPointAnalysisMapper weakPointAnalysisMapper;

    @Resource
    private ObjectMapper objectMapper;

    /**
     * 保存薄弱点分析结果到数据库
     *
     * @param subjectWeakPointsList 按学科分组的薄弱点分析结果
     */
    @Transactional
    public void saveWeakPointAnalysis(List<SubjectWeakPointsVO> subjectWeakPointsList) {
        if (subjectWeakPointsList == null || subjectWeakPointsList.isEmpty()) {
            return;
        }

        List<WeakPointAnalysisDO> entities = new ArrayList<>();
        LocalDateTime now = LocalDateTime.now();

        for (SubjectWeakPointsVO subjectVo : subjectWeakPointsList) {
            String subject = subjectVo.getSubject();

            // 删除该学科旧的数据
            weakPointAnalysisMapper.deleteBySubject(subject);

            // 准备新数据
            for (WeakPointAnalysisVO vo : subjectVo.getWeakPoints()) {
                WeakPointAnalysisDO entity = new WeakPointAnalysisDO();
                entity.setId(UUID.randomUUID().toString());
                entity.setSubject(subject);
                entity.setKnowledgePoint(vo.getKnowledgePoint());
                entity.setErrorCount(vo.getErrorCount());
                entity.setSuggestion(vo.getSuggestion());
                entity.setAnalysisTime(now);

                // 将相关题目ID列表转为JSON
                entity.setRelatedQuestionIds(
                        JsonUtils.toJson(vo.getRelatedQuestionIds(), objectMapper)
                );

                entities.add(entity);
            }
        }

        // 批量插入新数据
        if (!entities.isEmpty()) {
            weakPointAnalysisMapper.batchInsertOrUpdate(entities);
            log.info("已保存 {} 条薄弱点分析结果", entities.size());
        }
    }
}

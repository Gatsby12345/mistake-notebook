package com.mistakenote.entity.converter;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mistakenote.entity.domain.ErrorRecordDO;
import com.mistakenote.entity.domain.QuestionDO;
import com.mistakenote.entity.model.QuestionModel;
import com.mistakenote.entity.vo.ErrorRecordVO;
import com.mistakenote.entity.vo.QuestionDetailVO;
import com.mistakenote.entity.vo.QuestionListVO;
import com.mistakenote.entity.model.ErrorRecordModel;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Component
@Slf4j
public class QuestionConverter {

    @Resource
    private ObjectMapper objectMapper;

    public QuestionModel toDomain(QuestionDO entity, List<ErrorRecordModel> errors) {
        QuestionModel questionModel = new QuestionModel();
        BeanUtils.copyProperties(entity, questionModel);
        questionModel.setErrors(errors != null ? errors : new ArrayList<>());
        questionModel.setKnowledgePoints(parseKnowledgePoints(entity.getKnowledgePoints()));
        return questionModel;
    }

    public QuestionDO toDO(QuestionModel questionModel) {
        QuestionDO entity = new QuestionDO();
        BeanUtils.copyProperties(questionModel, entity);
        entity.setId(questionModel.getId() != null ? questionModel.getId() : UUID.randomUUID().toString());

        try {
            if (questionModel.getKnowledgePoints() != null && !questionModel.getKnowledgePoints().isEmpty()) {
                entity.setKnowledgePoints(objectMapper.writeValueAsString(questionModel.getKnowledgePoints()));
            }
        } catch (Exception e) {
            entity.setKnowledgePoints("[]");
        }

        return entity;
    }

    public ErrorRecordModel toDomain(ErrorRecordDO entity) {
        ErrorRecordModel record = new ErrorRecordModel();
        BeanUtils.copyProperties(entity, record);
        return record;
    }

    public ErrorRecordDO toDO(ErrorRecordModel record) {
        ErrorRecordDO entity = new ErrorRecordDO();
        BeanUtils.copyProperties(record, entity);
        entity.setId(record.getId() != null ? record.getId() : UUID.randomUUID().toString());
        return entity;
    }

    public QuestionDetailVO toDetailVO(QuestionModel questionModel) {
        QuestionDetailVO response = new QuestionDetailVO();
        BeanUtils.copyProperties(questionModel, response);

        if (questionModel.getErrors() != null) {
            response.setErrorHistory(
                    questionModel.getErrors().stream()
                            .map(this::toErrorRecordVO)
                            .toList()
            );
        }

        return response;
    }

    public ErrorRecordVO toErrorRecordVO(ErrorRecordModel record) {
        ErrorRecordVO response = new ErrorRecordVO();
        BeanUtils.copyProperties(record, response);
        return response;
    }

    public QuestionListVO toListVO(QuestionDO entity, int errorCount, int reviewCount) {
        QuestionListVO vo = new QuestionListVO();
        BeanUtils.copyProperties(entity, vo);
        vo.setErrorCount(errorCount);
        vo.setReviewCount(reviewCount);
        vo.setKnowledgePoints(parseKnowledgePoints(entity.getKnowledgePoints()));
        return vo;
    }

    // 解析知识点
    private List<String> parseKnowledgePoints(String knowledgePoints){
        // 解析知识点列表
        try {
            if (knowledgePoints != null && !knowledgePoints.isEmpty()) {
                return objectMapper.readValue(knowledgePoints, new TypeReference<>() {});
            } else {
                return new ArrayList<>();
            }
        } catch (Exception e) {
            log.error("解析知识点失败", e);
            return new ArrayList<>();
        }
    }
}

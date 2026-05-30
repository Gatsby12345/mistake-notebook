package com.mistakenote.service.impl;

import com.mistakenote.entity.domain.SubjectDO;
import com.mistakenote.mapper.SubjectMapper;
import com.mistakenote.service.SubjectService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * 科目服务实现
 * <p>
 * 负责科目业务逻辑：查询、自动创建、数量统计
 *
 * @author mistake-note
 * @version 1.0.0
 * @see SubjectService
 */
@Slf4j
@Service
public class SubjectServiceImpl implements SubjectService {

    @Resource
    private SubjectMapper subjectMapper;

    /**
     * 获取所有科目列表
     * <p>
     * 直接查询 subject 表，无需对 question 表分组聚合，效率更高
     *
     * @return 科目列表，按题目数量降序排列
     */
    @Override
    public List<SubjectDO> listAll() {
        return subjectMapper.selectAll();
    }

    /**
     * 确保科目存在
     * <p>
     * 1. 根据科目名称查询是否已存在
     * 2. 不存在则从 SubjectEnum 获取配置并创建新科目
     * 3. 如果枚举中找不到，则使用 OTHER 作为默认配置
     *
     * @param subjectName 学科名称，如：数学、物理
     */
    @Override
    public void ensureSubjectExists(String subjectName) {
        if (subjectName == null || subjectName.isEmpty()) {
            log.warn("科目名称为空，跳过科目检查");
            return;
        }

        // 查询科目是否已存在
        SubjectDO existingSubject = subjectMapper.selectByName(subjectName);
        if (existingSubject != null) {
            log.debug("科目已存在: {}", subjectName);
            return;
        }

        // 创建新科目
        SubjectDO subject = new SubjectDO();
        subject.setId(UUID.randomUUID().toString());
        subject.setName(subjectName);
        subject.setProblemCount(0);
        subject.setCreatedAt(LocalDateTime.now());
        subject.setUpdatedAt(LocalDateTime.now());

        subjectMapper.insert(subject);
        log.info("自动创建新科目: {}", subjectName);
    }

    /**
     * 增加题目数量
     * <p>
     * 在录入错题时调用，更新对应科目的题目数量
     *
     * @param subjectName 学科名称
     */
    @Override
    public void incrementProblemCount(String subjectName) {
        if (subjectName == null || subjectName.isEmpty()) {
            return;
        }
        int rows = subjectMapper.incrementProblemCount(subjectName);
        if (rows > 0) {
            log.debug("科目题目数量+1: {}", subjectName);
        }
    }
}

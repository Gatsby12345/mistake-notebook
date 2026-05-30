package com.mistakenote.service;

import com.mistakenote.entity.domain.SubjectDO;

import java.util.List;

/**
 * 科目服务接口
 * <p>
 * 负责科目相关操作：
 * - 查询所有科目
 * - 自动维护科目表（录入错题时自动添加新科目）
 *
 * @author mistake-note
 * @version 1.0.0
 */
public interface SubjectService {

    /**
     * 获取所有科目列表
     * <p>
     * 按题目数量降序排列
     *
     * @return 科目列表
     */
    List<SubjectDO> listAll();

    /**
     * 确保科目存在
     * <p>
     * 根据科目名称判断是否存在，不存在则自动创建新科目。
     * 用于录入错题时自动维护科目表。
     *
     * @param subjectName 学科名称，如：数学、物理
     */
    void ensureSubjectExists(String subjectName);

    /**
     * 增加题目数量
     * <p>
     * 在录入错题时调用，更新对应科目的题目数量
     *
     * @param subjectName 学科名称
     */
    void incrementProblemCount(String subjectName);
}

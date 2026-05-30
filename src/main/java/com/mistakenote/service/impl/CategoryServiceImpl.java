package com.mistakenote.service.impl;

import com.mistakenote.entity.domain.SubjectDO;
import com.mistakenote.entity.enums.SubjectEnum;
import com.mistakenote.entity.vo.CategoriesResponseVO;
import com.mistakenote.entity.vo.CategoryVO;
import com.mistakenote.entity.vo.StatsResponseVO;
import com.mistakenote.mapper.QuestionMapper;
import com.mistakenote.mapper.ReviewScheduleMapper;
import com.mistakenote.service.CategoryService;
import com.mistakenote.service.SubjectService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 分类和统计服务实现
 * <p>
 * 负责首页展示数据的聚合计算：
 * - 学科分类列表（按学科统计错题数量）
 * - 统计数据（总错题数、今日待复习、掌握率）
 *
 * @author mistake-note
 * @version 1.0.0
 * @see CategoryService
 */
@Slf4j
@Service
public class CategoryServiceImpl implements CategoryService {

    @Resource
    private QuestionMapper questionMapper;

    @Resource
    private ReviewScheduleMapper reviewScheduleMapper;

    @Resource
    private SubjectService subjectService;


    /**
     * 获取分类列表
     * <p>
     * 1. 从 subject 表直接查询所有科目（无需对 question 表分组聚合）
     * 2. 根据学科配置补充显示信息（名称、图标、颜色）
     * 3. 组装分类列表响应
     *
     * @return 分类列表响应，包含学科信息和错题数量
     */
    @Override
    public CategoriesResponseVO listCategories() {
        List<SubjectDO> subjects = subjectService.listAll();
        List<CategoryVO> categories = new ArrayList<>();

        for (SubjectDO subject : subjects) {
            SubjectEnum subjectEnum = SubjectEnum.getSubjectConfig(subject.getName());

            // 空指针防护：未知的学科类型跳过
            if (subjectEnum == null) {
                log.warn("未知的学科类型: {}", subject.getName());
                continue;
            }

            categories.add(CategoryVO.builder()
                    .id(subjectEnum.name())
                    .name(subject.getName())
                    .emoji(subjectEnum.getEmoji())
                    .color(subjectEnum.getColor())
                    .problemCount(subject.getProblemCount())
                    .build());
        }

        return CategoriesResponseVO.builder()
                .categories(categories)
                .total(categories.size())
                .build();
    }

    /**
     * 获取统计数据
     * <p>
     * 1. 查询总错题数
     * 2. 查询今日待复习数量
     *
     * @return 统计数据响应，包含总题数、今日复习数
     */
    @Override
    public StatsResponseVO getStats() {
        long total = questionMapper.count();
        long pending = reviewScheduleMapper.countTodayPending(LocalDateTime.now());

        return StatsResponseVO.builder()
                .totalProblems((int) total)
                .todayReviewCount((int) pending)
                .build();
    }
}

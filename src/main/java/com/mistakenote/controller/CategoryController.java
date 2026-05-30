package com.mistakenote.controller;

import com.mistakenote.entity.vo.CategoriesResponseVO;
import com.mistakenote.entity.vo.ResultEntity;
import com.mistakenote.entity.vo.StatsResponseVO;
import com.mistakenote.service.CategoryService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 错题本分类和统计 REST API 控制器
 * <p>
 * 提供首页展示所需的数据接口：
 * - 分类列表（学科列表）
 * - 统计数据（总错题数、今日待复习、掌握率）
 *
 * @author mistake-note
 * @version 1.0.0
 * @see CategoryService
 */
@RestController
@RequestMapping("/api")
public class CategoryController {

    @Resource
    private CategoryService categoryService;

    /**
     * 获取分类列表
     * <p>
     * 从 question 表按学科分组统计，返回学科分类列表
     *
     * @return 分类列表响应，包含学科代码、名称、图标、错题数量
     */
    @PostMapping("/categories")
    public ResultEntity<CategoriesResponseVO> listCategories() {
        return ResultEntity.success(categoryService.listCategories());
    }

    /**
     * 获取统计数据
     * <p>
     * 动态计算：
     * - 总错题数：question 表总数
     * - 今日待复习：review_schedule 表中计划时间<=当前且未完成的数量
     * - 掌握率：已复习题目占比
     *
     * @return 统计数据响应
     */
    @PostMapping("/stats")
    public ResultEntity<StatsResponseVO> getStats() {
        return ResultEntity.success(categoryService.getStats());
    }
}

package com.mistakenote.service;

import com.mistakenote.entity.vo.CategoriesResponseVO;
import com.mistakenote.entity.vo.StatsResponseVO;

/**
 * 分类和统计服务接口
 * <p>
 * 负责首页展示数据的聚合计算：
 * - 学科分类列表（按学科统计错题数量）
 * - 统计数据（总错题数、今日待复习、掌握率）
 *
 * @author mistake-note
 * @version 1.0.0
 */
public interface CategoryService {

    /**
     * 获取分类列表
     * <p>
     * 从 question 表按学科分组统计，返回学科分类列表
     *
     * @return 分类列表响应，包含学科代码、名称、图标、错题数量
     */
    CategoriesResponseVO listCategories();

    /**
     * 获取统计数据
     * <p>
     * 动态计算总错题数、今日待复习数和掌握率
     *
     * @return 统计数据响应
     */
    StatsResponseVO getStats();
}

package com.mistakenote.service;

import com.mistakenote.entity.param.PageQueryRequest;
import com.mistakenote.entity.vo.PageResult;
import com.mistakenote.entity.vo.QuestionDetailVO;
import com.mistakenote.entity.vo.QuestionListVO;

/**
 * 错题服务接口
 * <p>
 * 负责错题的核心业务逻辑：
 * - 错题查询（详情、分页列表）
 * - 错题删除（级联删除关联数据）
 *
 * @author mistake-note
 * @version 1.0.0
 */
public interface QuestionService {

    /**
     * 获取错题详情
     *
     * @param id 错题唯一标识
     * @return 错题详细信息，包含历次错误记录
     */
    QuestionDetailVO get(String id);

    /**
     * 获取错题列表（分页）
     * <p>
     * 支持按学科筛选，包含错误次数和复习次数统计
     *
     * @param request 分页查询请求，包含学科、页码、每页大小
     * @return 分页结果，包含错题列表和总数
     */
    PageResult<QuestionListVO> list(PageQueryRequest request);

    /**
     * 删除错题
     * <p>
     * 级联删除关联的错误记录、复习计划和向量索引
     *
     * @param id 错题唯一标识
     */
    void delete(String id);

    /**
     * 加载图片
     * <p>
     * 根据相对路径获取存储的图片文件内容
     *
     * @param path 图片相对路径
     * @return 图片二进制内容
     */
    byte[] loadImage(String path);
}

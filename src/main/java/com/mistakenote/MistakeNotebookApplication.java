package com.mistakenote;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 智能错题本应用入口类
 * <p>
 * 基于 Spring AI + MILVUS 向量数据库 + MySQL 构建的智能错题本系统
 * <p>
 * 核心功能：
 * - 错题录入与管理（支持 OCR 识别）
 * - 相似题语义检索（RAG）
 * - 薄弱知识点分析
 * - 基于艾宾浩斯遗忘曲线的智能复习计划
 *
 * @author mistake-note
 * @version 1.0.0
 * @since 2026
 */
@SpringBootApplication
@EnableScheduling
public class MistakeNotebookApplication {

    /**
     * 应用入口方法
     *
     * @param args 命令行参数
     */
    public static void main(String[] args) {
        SpringApplication.run(MistakeNotebookApplication.class, args);
    }
}

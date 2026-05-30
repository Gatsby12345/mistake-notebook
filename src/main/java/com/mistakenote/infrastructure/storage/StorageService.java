package com.mistakenote.infrastructure.storage;

/**
 * 文件存储服务接口
 *
 * 提供文件的上传、下载、删除等操作
 *
 * 当前实现：本地文件系统存储
 * 未来可扩展：云存储（OSS、S3 等）
 *
 * 存储结构：
 * uploads/
 *   └── 2024/
 *       └── 01/
 *           └── xxx.jpg
 *
 * 文件访问路径：
 * /api/questions/upload/{relativePath}
 *
 * @author mistake-note
 * @version 1.0.0
 * @see LocalFileStorageService
 */
public interface StorageService {

    /**
     * 存储文件
     *
     * 将文件保存到存储系统，返回相对路径
     *
     * 存储规则：
     * - 生成 UUID 作为文件名
     * - 按日期（年/月）分目录存储
     * - 保留原始文件扩展名
     *
     * 文件访问路径为：/api/questions/upload/{relativePath}
     *
     * @param content          文件二进制内容
     * @param originalFilename 原始文件名（用于获取扩展名）
     * @return 存储后的相对路径，如 "2024/01/xxx.jpg"
     */
    String store(byte[] content, String originalFilename);

    /**
     * 读取文件
     *
     * @param path 文件相对路径
     * @return 文件二进制内容
     * @throws RuntimeException 文件不存在或读取失败时抛出
     */
    byte[] load(String path);

    /**
     * 删除文件
     *
     * @param path 文件相对路径
     */
    void delete(String path);

    /**
     * 检查文件是否存在
     *
     * @param path 文件相对路径
     * @return 是否存在
     */
    boolean exists(String path);
}

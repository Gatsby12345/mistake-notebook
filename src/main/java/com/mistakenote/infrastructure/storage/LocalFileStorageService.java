package com.mistakenote.infrastructure.storage;

import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

/**
 * 本地文件存储服务实现
 *
 * 基于本地文件系统的文件存储
 *
 * 文件访问路径：/api/questions/upload/{relativePath}
 *
 * @author mistake-note
 * @version 1.0.0
 */
@Slf4j
@Service
public class LocalFileStorageService implements StorageService {

    @Value("${mistake-notebook.storage.local.path:./uploads}")
    private String basePath;

    private Path storagePath;

    @PostConstruct
    public void init() {
        this.storagePath = Paths.get(basePath).toAbsolutePath().normalize();
        try {
            Files.createDirectories(storagePath);
            log.info("文件存储目录: {}", storagePath);
        } catch (IOException e) {
            throw new RuntimeException("无法创建存储目录: " + storagePath, e);
        }
    }

    /**
     * 存储文件
     * <p>
     * 生成唯一文件名并按日期分目录存储
     *
     * @param content         文件内容
     * @param originalFilename 原始文件名
     * @return 文件相对路径（格式：yyyy/MM/uuid.ext）
     * @throws RuntimeException 存储失败时抛出
     */
    @Override
    public String store(byte[] content, String originalFilename) {
        try {
            // 生成文件名
            String uuid = UUID.randomUUID().toString().replace("-", "");
            String extension = getExtension(originalFilename);
            String filename = uuid + (extension.isEmpty() ? "" : "." + extension);

            // 按日期分目录
            String datePath = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy/MM"));
            Path directory = storagePath.resolve(datePath);
            Files.createDirectories(directory);

            // 写入文件
            Path filePath = directory.resolve(filename);
            Files.write(filePath, content);

            String relativePath = datePath + "/" + filename;
            log.info("文件已保存: {}", relativePath);
            return relativePath;

        } catch (IOException e) {
            throw new RuntimeException("文件存储失败", e);
        }
    }

    /**
     * 加载文件
     * <p>
     * 根据相对路径读取文件内容，包含安全检查防止目录遍历攻击
     *
     * @param path 文件相对路径
     * @return 文件内容
     * @throws SecurityException 路径非法时抛出
     * @throws RuntimeException  读取失败时抛出
     */
    @Override
    public byte[] load(String path) {
        try {
            Path filePath = storagePath.resolve(path).normalize();
            // 安全检查：确保路径在存储目录内
            if (!filePath.startsWith(storagePath)) {
                throw new SecurityException("非法文件路径");
            }
            return Files.readAllBytes(filePath);
        } catch (IOException e) {
            throw new RuntimeException("文件读取失败: " + path, e);
        }
    }

    /**
     * 删除文件
     * <p>
     * 根据相对路径删除文件，包含安全检查
     *
     * @param path 文件相对路径
     * @throws SecurityException 路径非法时抛出
     * @throws RuntimeException  删除失败时抛出
     */
    @Override
    public void delete(String path) {
        try {
            Path filePath = storagePath.resolve(path).normalize();
            if (!filePath.startsWith(storagePath)) {
                throw new SecurityException("非法文件路径");
            }
            Files.deleteIfExists(filePath);
            log.info("文件已删除: {}", path);
        } catch (IOException e) {
            throw new RuntimeException("文件删除失败: " + path, e);
        }
    }

    /**
     * 检查文件是否存在
     * <p>
     * 根据相对路径检查文件是否存在，包含安全检查
     *
     * @param path 文件相对路径
     * @return 文件是否存在
     */
    @Override
    public boolean exists(String path) {
        try {
            Path filePath = storagePath.resolve(path).normalize();
            return filePath.startsWith(storagePath) && Files.exists(filePath);
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 获取文件扩展名
     *
     * @param filename 文件名
     * @return 扩展名（小写），无扩展名时返回空字符串
     */
    private String getExtension(String filename) {
        if (filename == null || filename.lastIndexOf(".") == -1) {
            return "";
        }
        return filename.substring(filename.lastIndexOf(".") + 1).toLowerCase();
    }
}

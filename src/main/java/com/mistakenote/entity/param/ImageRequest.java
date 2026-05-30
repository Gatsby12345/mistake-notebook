package com.mistakenote.entity.param;

import lombok.Data;

/**
 * 图片获取请求参数
 * <p>
 * 用于获取存储的图片文件
 */
@Data
public class ImageRequest {

    /**
     * 图片相对路径（支持多级路径，如 2024/01/xxx.jpg）
     */
    private String path;
}

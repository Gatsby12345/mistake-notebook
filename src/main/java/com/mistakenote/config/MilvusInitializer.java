package com.mistakenote.config;

import io.milvus.client.MilvusServiceClient;
import io.milvus.common.clientenum.ConsistencyLevelEnum;
import io.milvus.grpc.DataType;
import io.milvus.param.IndexType;
import io.milvus.param.MetricType;
import io.milvus.param.collection.CollectionSchemaParam;
import io.milvus.param.collection.CreateCollectionParam;
import io.milvus.param.collection.FieldType;
import io.milvus.param.collection.HasCollectionParam;
import io.milvus.param.index.CreateIndexParam;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.stereotype.Component;

/**
 * Milvus 集合初始化器
 * <p>
 * 在应用启动完成后初始化 Milvus Collection 和索引
 *
 * @author mistake-note
 * @version 1.0.0
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MilvusInitializer implements ApplicationListener<ApplicationReadyEvent> {

    private final MilvusServiceClient client;

    @Value("${spring.ai.vectorstore.milvus.database-name:default}")
    private String databaseName;

    @Value("${spring.ai.vectorstore.milvus.collection-name:mistake_notebook}")
    private String collectionName;

    @Value("${spring.ai.vectorstore.milvus.embedding-dimension:1024}")
    private int embeddingDimension;

    @Value("${spring.ai.vectorstore.milvus.index-type:IVF_FLAT}")
    private String indexType;

    @Value("${spring.ai.vectorstore.milvus.metric-type:COSINE}")
    private String metricType;

    @Override
    public void onApplicationEvent(@NotNull ApplicationReadyEvent event) {
        initCollection();
    }

    private void initCollection() {
        // 检查 Collection 是否已存在
        HasCollectionParam hasCollectionParam = HasCollectionParam.newBuilder()
                .withCollectionName(collectionName)
                .build();

        boolean exists = client.hasCollection(hasCollectionParam).getData();

        if (exists) {
            log.info("Milvus Collection '{}' 已存在，跳过初始化", collectionName);
            return;
        }

        log.info("开始创建 Milvus Collection: {}", collectionName);

        // 定义字段
        FieldType questionId = FieldType.newBuilder()
                .withName("questionId")
                .withDataType(DataType.VarChar)
                .withMaxLength(64)
                .withPrimaryKey(true)
                .build();
        FieldType subject = FieldType.newBuilder()
                .withName("subject")
                .withDataType(DataType.VarChar)
                .withMaxLength(64)
                .build();
        FieldType knowledgePoints = FieldType.newBuilder()
                .withName("knowledgePoints")
                .withDataType(DataType.Array)
                .withElementType(DataType.VarChar)
                .withMaxCapacity(10)
                .withMaxLength(100)
                .build();
        FieldType type = FieldType.newBuilder()
                .withName("type")
                .withDataType(DataType.VarChar)
                .withMaxLength(64)
                .build();
        FieldType difficulty = FieldType.newBuilder()
                .withName("difficulty")
                .withDataType(DataType.VarChar)
                .withMaxLength(64)
                .build();
        FieldType date = FieldType.newBuilder()
                .withName("date")
                .withDataType(DataType.Int64)
                .withMaxLength(64)
                .build();

        FieldType vectorField = FieldType.newBuilder()
                .withName("embedding")
                .withDataType(DataType.FloatVector)
                .withDimension(embeddingDimension)
                .build();
        FieldType contentField = FieldType.newBuilder()
                .withName("content")
                .withDataType(DataType.VarChar)
                .withMaxLength(65535)
                .build();
        // Metadata 字段（Spring AI Milvus 使用 JSON 存储 metadata）
        FieldType metadataField = FieldType.newBuilder()
                .withName("metadata")
                .withDataType(DataType.JSON)
                .build();

        // 创建 Collection
        CreateCollectionParam createCollectionParam = CreateCollectionParam.newBuilder()
                .withCollectionName(collectionName)
                .withDatabaseName(databaseName)
                .withDescription("错题本题目向量存储")
                .withSchema(CollectionSchemaParam.newBuilder()
                        .addFieldType(questionId)
                        .addFieldType(subject)
                        .addFieldType(knowledgePoints)
                        .addFieldType(type)
                        .addFieldType(difficulty)
                        .addFieldType(date)
                        .addFieldType(vectorField)
                        .addFieldType(contentField)
                        .addFieldType(metadataField).build())
                .withConsistencyLevel(ConsistencyLevelEnum.SESSION)
                .build();

        client.createCollection(createCollectionParam);

        // 创建向量索引
        IndexType idxType = IndexType.valueOf(indexType);
        MetricType mtType = MetricType.valueOf(metricType);

        CreateIndexParam createIndexParam = CreateIndexParam.newBuilder()
                .withCollectionName(collectionName)
                .withFieldName("embedding")
                .withIndexType(idxType)
                .withMetricType(mtType)
                .withExtraParam(buildIndexExtraParam(idxType))
                .withSyncMode(Boolean.TRUE)
                .build();

        client.createIndex(createIndexParam);

        // 创建标量索引（用于提升过滤查询性能）
        createScalarIndex("knowledgePoints");
        createScalarIndex("subject");

        log.info("Milvus Collection '{}' 创建成功", collectionName);
    }

    /**
     * 创建标量字段索引（用于提升过滤查询性能）
     */
    private void createScalarIndex(String fieldName) {
        try {
            io.milvus.param.index.CreateIndexParam scalarIndexParam = io.milvus.param.index.CreateIndexParam.newBuilder()
                    .withCollectionName(collectionName)
                    .withFieldName(fieldName)
                    .withIndexType(IndexType.INVERTED)
                    .withSyncMode(Boolean.TRUE)
                    .build();

            client.createIndex(scalarIndexParam);
            log.info("标量索引创建成功: {}.{} (类型: INVERTED)", collectionName, fieldName);
        } catch (Exception e) {
            log.warn("标量索引创建失败: {}.{}, 原因: {}", collectionName, fieldName, e.getMessage());
        }
    }

    /**
     * 构建索引额外参数
     */
    private String buildIndexExtraParam(IndexType indexType) {
        return switch (indexType) {
            case IVF_FLAT, IVF_SQ8, IVF_PQ -> "{\"nlist\": 128}";
            case HNSW -> "{\"M\": 16, \"efConstruction\": 200}";
            case FLAT -> "{}";
            default -> "{\"nlist\": 128}";
        };
    }
}

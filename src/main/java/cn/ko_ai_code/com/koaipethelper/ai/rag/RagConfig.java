package cn.ko_ai_code.com.koaipethelper.ai.rag;

import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.Metadata;
import dev.langchain4j.data.document.loader.FileSystemDocumentLoader;
import dev.langchain4j.data.document.parser.apache.pdfbox.ApachePdfBoxDocumentParser;
import dev.langchain4j.data.document.splitter.DocumentByParagraphSplitter;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.rag.content.retriever.ContentRetriever;
import dev.langchain4j.rag.content.retriever.EmbeddingStoreContentRetriever;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.store.embedding.EmbeddingStoreIngestor;
import dev.langchain4j.store.embedding.pgvector.PgVectorEmbeddingStore;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.sql.DataSource;
import java.nio.file.FileSystems;
import java.nio.file.Path;
import java.nio.file.PathMatcher;
import java.nio.file.Paths;
import java.util.List;

/**
 * 加载 RAG
 */
@Slf4j
@Configuration
public class RagConfig {

    @Resource
    private EmbeddingModel qwenEmbeddingModel;

    @Resource
    private DataSource dataSource;

    // 标记是否已初始化，避免重复插入
    private volatile boolean isDataIngested = false;

    @Bean
    public ContentRetriever contentRetriever() {
        PgVectorEmbeddingStore embeddingStore = PgVectorEmbeddingStore.datasourceBuilder()
                .datasource(dataSource)
                .table("my_embeddings") // 自定义表名
                .dimension(1024) // 根据你的 Embedding 模型维度设置，如 OpenAI text-embedding-3-small
                .createTable(true) // 是否自动建表
                .dropTableFirst(false)
                .build();

        initializeEmbeddingStore(embeddingStore);



        // 4. 自定义内容查询器
        ContentRetriever contentRetriever = EmbeddingStoreContentRetriever.builder()
                .embeddingStore(embeddingStore)
                .embeddingModel(qwenEmbeddingModel)
                .maxResults(5) // 最多 5 个检索结果
                .minScore(0.75) // 过滤掉分数小于 0.75 的结果
                .build();
        return contentRetriever;
    }

    /**
     * 初始化向量库：解析文档 → 分割 → 嵌入 → 存入 pgvector
     * 使用 volatile + 双重检查，确保多线程安全且只执行一次
     */
    private void initializeEmbeddingStore(PgVectorEmbeddingStore embeddingStore) {
        if (isDataIngested) {
            return; // 已初始化过，直接返回
        }
        synchronized (this) {
            if (isDataIngested) {
                return;
            }

            try {
                log.info("🚀 开始初始化 RAG 向量库...");

                // ---- 2.1 加载文档（修复路径问题）----
                // 方案 A：使用绝对路径（开发环境）
                Path docsPath = Paths.get("src/main/resources/docs").toAbsolutePath();
                // 方案 B：生产环境建议用 ClassPathDocumentLoader（见下方备注）

                PathMatcher pdfMatcher = FileSystems.getDefault().getPathMatcher("glob:**.pdf");

                List<Document> documents = FileSystemDocumentLoader.loadDocuments(
                        docsPath.toString(),
                        pdfMatcher,
                        new ApachePdfBoxDocumentParser() // 显式指定 PDF 解析器
                );
                log.info("📄 已加载 {} 个 PDF 文档", documents.size());

                // ---- 2.2 文档分割 ----
                DocumentByParagraphSplitter splitter = new DocumentByParagraphSplitter(1000, 200);

                // ---- 2.3 构建 Ingestor（数据管道）----
                EmbeddingStoreIngestor ingestor = EmbeddingStoreIngestor.builder()
                        .documentSplitter(splitter)
                        // 🔥 优化：文件名放 metadata，不要拼接到 text（避免污染向量语义）
                        .textSegmentTransformer(segment -> {
                            // 保留原文本，仅增强 metadata
                            Metadata meta = segment.metadata().copy();
                            meta.put("source_file", meta.getString("file_name")); // 重命名字段更清晰
                            return TextSegment.from(segment.text(), meta);
                        })
                        .embeddingModel(qwenEmbeddingModel)
                        .embeddingStore(embeddingStore)
                        .build();

                // ---- 2.4 执行 ingestion（嵌入 + 存储）----
                ingestor.ingest(documents);

                isDataIngested = true;

            } catch (Exception e) {
                log.error("❌ RAG 初始化失败", e);
                // 生产环境建议：抛出异常阻止应用启动，避免提供不完整服务
                throw new RuntimeException("RAG 向量库初始化失败", e);
            }
        }
    }
}

package cn.ko_ai_code.com.koaipethelper.ai;

import dev.langchain4j.mcp.McpToolProvider;
import dev.langchain4j.memory.ChatMemory;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.rag.content.retriever.ContentRetriever;
import dev.langchain4j.service.AiServices;
import jakarta.annotation.Resource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AiPetHelperServiceFactory {

    @Resource
    private ChatModel myQwenChatModel;

/*    @Bean
    public AiPetHelperService aiCodeHelperService() {
        return AiServices.create(AiPetHelperService.class, myQwenChatModel);
    }*/

    @Resource
    private McpToolProvider mcpToolProvider;

    @Resource
    private StreamingChatModel qwenStreamingChatModel;

    @Bean
    public AiPetHelperService aiPetHelperService(ContentRetriever contentRetriever) {
        // 会话记忆
        ChatMemory chatMemory = MessageWindowChatMemory.withMaxMessages(10);
        AiPetHelperService aiPetHelperService = AiServices.builder(AiPetHelperService.class)
                .chatModel(myQwenChatModel)
                //流式对话模型
                .streamingChatModel(qwenStreamingChatModel)
                //对话记忆
                .chatMemory(chatMemory)
                .chatMemoryProvider(memoryId -> MessageWindowChatMemory.withMaxMessages(20))
                //RAG
                .contentRetriever(contentRetriever)
                .toolProvider(mcpToolProvider)//MCP工具调用
                .build();
        return aiPetHelperService;

    }

}

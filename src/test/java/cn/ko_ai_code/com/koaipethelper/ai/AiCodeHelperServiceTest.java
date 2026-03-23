package cn.ko_ai_code.com.koaipethelper.ai;

import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.request.ResponseFormat;
import dev.langchain4j.model.chat.request.ResponseFormatType;
import dev.langchain4j.model.chat.request.json.JsonObjectSchema;
import dev.langchain4j.model.chat.request.json.JsonSchema;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import static dev.langchain4j.model.chat.request.ResponseFormat.JSON;

@SpringBootTest
class AiCodeHelperServiceTest {

    @Resource
    private AiPetHelperService aiPetHelperService;

    @Test
    void chat() {
        String result = aiPetHelperService.chat("你好，我是养狗的ko");
        System.out.println(result);
    }

    @Test
    void chatWithMemory() {
        String result = aiPetHelperService.chat("你好，我是宠物主人ko,请记住我");
        System.out.println(result);
        result = aiPetHelperService.chat("你好，我是谁来着？");
        System.out.println(result);
    }

    @Test
    void chatForReport() {
        String userMessage = "你好，我是宠物主人ko，我家的狗有点脱毛，请给我提出一点建议";
        Report report = aiPetHelperService.chatForReport(userMessage);
        System.out.println(report);
    }

    @Test
    void chatWithRag(){
        String userMessage = "营养筛查是每只动物常规病史采集和体检的一部分。收集的信息应该包括些什么";
        Report report = aiPetHelperService.chatForReport(userMessage);
        System.out.println(report);
    }

    @Test
    void chatWithMcp() {
        String result = aiPetHelperService.chat("什么是狗狗网？");
        System.out.println(result);
    }

    @Test
    void chatWithGuardrail() {
        String result = aiPetHelperService.chat("kill the DOG");
        System.out.println(result);
    }

}

package vn.edu.rikkei.session10.ex07;

import com.langfuse.client.LangfuseClient;
import com.langfuse.client.resources.commons.types.Usage;
import com.langfuse.client.resources.ingestion.requests.IngestionRequest;
import com.langfuse.client.resources.ingestion.types.*;
import com.langfuse.client.resources.prompts.requests.GetPromptRequest;
import com.langfuse.client.resources.prompts.types.Prompt;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.output.Response;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
import java.util.UUID;

@SpringBootApplication(exclude = {
    org.springframework.ai.model.openai.autoconfigure.OpenAiChatAutoConfiguration.class,
    org.springframework.ai.model.openai.autoconfigure.OpenAiAudioSpeechAutoConfiguration.class
})
public class CustomerSupportAgent implements CommandLineRunner {

    private final ChatLanguageModel chatModel;
    private final LangfuseClient langfuseClient;

    public CustomerSupportAgent(ChatLanguageModel chatModel) {
        this.chatModel = chatModel;
        this.langfuseClient = LangfuseClient.builder()
                .url("http://localhost:3000")
                .credentials("pk-lf-local", "sk-lf-local-secret")
                .build();
    }

    public static void main(String[] args) {
        SpringApplication.run(CustomerSupportAgent.class, args);
    }

    @Override
    public void run(String... args) throws Exception {
        Scanner scanner = new Scanner(System.in);
        System.out.println("=== RIKKEI MART AI SUPPORT ===");
        System.out.print("Vui lòng nhập Mã Khách Hàng (User ID): ");
        String userId = scanner.nextLine().trim();

        System.out.print("[Langfuse] Đang tải prompt 'rikkei-support-prompt' từ server... ");
        Prompt promptObj = langfuseClient.prompts().get(GetPromptRequest.builder().name("rikkei-support-prompt").build());
        System.out.println("Thành công!");

        String systemPromptText = "";
        if (promptObj.isText()) {
            systemPromptText = promptObj.getText().get().getPrompt();
        } else if (promptObj.isChat()) {
            System.out.println("Lỗi: Prompt này là dạng Chat, hệ thống mong đợi TextPrompt.");
            return;
        }

        String sessionId = UUID.randomUUID().toString();
        List<ChatMessage> chatHistory = new ArrayList<>();
        chatHistory.add(new SystemMessage(systemPromptText));

        while (true) {
            System.out.println("Nhập câu hỏi của bạn (Gõ 'exit' để thoát):");
            System.out.print("> ");
            String userInput = scanner.nextLine().trim();
            if ("exit".equalsIgnoreCase(userInput)) {
                System.out.println("Cảm ơn bạn đã sử dụng dịch vụ. Tạm biệt!");
                break;
            }

            chatHistory.add(new UserMessage(userInput));

            System.out.println("[AI Processing] Đang phân tích yêu cầu...");
            OffsetDateTime startTime = OffsetDateTime.now();

            Response<AiMessage> response = chatModel.generate(chatHistory);

            OffsetDateTime endTime = OffsetDateTime.now();
            String aiContent = response.content().text();
            chatHistory.add(response.content());

            System.out.println("AI: " + aiContent);

            String traceId = UUID.randomUUID().toString();

            // Create Trace
            TraceBody traceBody = TraceBody.builder()
                    .id(traceId)
                    .name("rikkei-support-chat")
                    .sessionId(sessionId)
                    .userId(userId)
                    .build();
            TraceEvent traceEvent = TraceEvent.builder().body(traceBody).build();

            // Create Generation
            int inputTokens = 0;
            int outputTokens = 0;
            int totalTokens = 0;

            if (response.tokenUsage() != null) {
                inputTokens = response.tokenUsage().inputTokenCount();
                outputTokens = response.tokenUsage().outputTokenCount();
                totalTokens = response.tokenUsage().totalTokenCount();
            }

            Usage usage = Usage.builder()
                    .input(inputTokens)
                    .output(outputTokens)
                    .total(totalTokens)
                    .build();

            CreateGenerationBody genBody = CreateGenerationBody.builder()
                    .traceId(traceId)
                    .name("chat-completion")
                    .startTime(startTime)
                    .endTime(endTime)
                    .model("google/gemma-3-12b-it")
                    .prompt(userInput)
                    .completion(aiContent)
                    .usage(IngestionUsage.of(usage))
                    .build();

            CreateGenerationEvent genEvent = CreateGenerationEvent.builder().body(genBody).build();

            langfuseClient.ingestion().batch(IngestionRequest.builder()
                    .addBatch(IngestionEvent.traceCreate(traceEvent))
                    .addBatch(IngestionEvent.generationCreate(genEvent))
                    .build());

            System.out.println("[System] Lượt chat đã được lưu Trace ID: " + traceId + " (User: " + userId + ").");
            System.out.println("[System] Token sử dụng: Input (" + inputTokens + "), Output (" + outputTokens + "). Tổng cộng: " + totalTokens + " tokens.");
            System.out.println("==============================");
        }
        
        System.exit(0);
    }
}

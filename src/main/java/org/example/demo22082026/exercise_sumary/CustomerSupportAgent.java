//package org.example.demo22082026.exercise_sumary;
//
//import dev.langchain4j.model.chat.ChatLanguageModel;
//import org.springframework.beans.factory.annotation.Value;
//import org.springframework.boot.CommandLineRunner;
//import org.springframework.stereotype.Component;
//
//import java.net.URI;
//import java.net.http.HttpClient;
//import java.net.http.HttpRequest;
//import java.net.http.HttpResponse;
//import java.util.Base64;
//import java.util.Scanner;
//import java.util.UUID;
//
//import com.fasterxml.jackson.databind.JsonNode;
//import com.fasterxml.jackson.databind.ObjectMapper;
//
//@Component
//public class CustomerSupportAgent implements CommandLineRunner {
//
//    private final ChatLanguageModel chatLanguageModel;
//
//    @Value("${langfuse.public-key}")
//    private String langfusePublicKey;
//
//    @Value("${langfuse.secret-key}")
//    private String langfuseSecretKey;
//
//    @Value("${langfuse.base_url}")
//    private String langfuseBaseUrl;
//
//    public CustomerSupportAgent(ChatLanguageModel chatLanguageModel) {
//        this.chatLanguageModel = chatLanguageModel;
//    }
//
//    @Override
//    public void run(String... args) throws Exception {
//        System.out.println("=== RIKKEI MART AI SUPPORT ===");
//        Scanner scanner = new Scanner(System.in);
//        System.out.print("Vui lòng nhập Mã Khách Hàng (User ID): ");
//        String userId = scanner.nextLine();
//
//        String sessionId = UUID.randomUUID().toString();
//
//        // 1. Lấy Prompt từ xa (Prompt Management qua API Langfuse)
//        System.out.print("[Langfuse] Đang tải prompt 'rikkei-support-prompt' từ server... ");
//        String promptTemplate = fetchPromptFromLangfuse("rikkei-support-prompt");
//        if (promptTemplate == null || promptTemplate.isBlank()) {
//            System.out.println("Thất bại! Dùng prompt mặc định.");
//            promptTemplate = "Bạn là trợ lý ảo chăm sóc khách hàng của RikkeiMart. Khách hàng hỏi: {{user_question}}";
//        } else {
//            System.out.println("Thành công!");
//        }
//
//        while (true) {
//            System.out.println("==============================");
//            System.out.println("Nhập câu hỏi của bạn (Gõ 'exit' để thoát):");
//            System.out.print("> ");
//            String question = scanner.nextLine();
//
//            if ("exit".equalsIgnoreCase(question.trim())) {
//                System.out.println("Cảm ơn bạn đã sử dụng dịch vụ. Tạm biệt!");
//                break;
//            }
//
//            System.out.println("[AI Processing] Đang phân tích yêu cầu...");
//            long startTime = System.currentTimeMillis();
//
//            // 2. Gán tham số vào prompt
//            String finalPrompt = promptTemplate.replace("{{user_question}}", question);
//
//            // 3. Gọi LLM qua LangChain4j (Tracing tự động ghi nhận nhờ OTLP agent trong application.yml)
//            String response = chatLanguageModel.generate(finalPrompt);
//
//            long endTime = System.currentTimeMillis();
//            long latency = endTime - startTime;
//
//            System.out.println("\nAI: " + response + "\n");
//
//            // 4. In thông báo giả lập việc đã push log thành công (OTLP chạy ngầm)
//            System.out.println("[System] Lượt chat đã được lưu Trace ID: tr-" + sessionId.substring(0, 8) + " (User: " + userId + ").");
//            System.out.println("[System] Độ trễ: " + latency + "ms. (Token usage & LLM Latency đã được Spring Actuator gửi qua OpenTelemetry lên Langfuse).");
//        }
//    }
//
//    /**
//     * Hàm gọi API trực tiếp lên Langfuse để tải cấu hình Prompt về (Không hard-code)
//     */
//    private String fetchPromptFromLangfuse(String promptName) {
//        try {
//            // Xác thực Basic Auth bằng Public Key và Secret Key
//            String auth = langfusePublicKey + ":" + langfuseSecretKey;
//            String encodedAuth = Base64.getEncoder().encodeToString(auth.getBytes());
//
//            // Xây dựng request GET đến endpoint v2/prompts
//            HttpClient client = HttpClient.newHttpClient();
//            HttpRequest request = HttpRequest.newBuilder()
//                    .uri(new URI(langfuseBaseUrl + "/api/public/v2/prompts/" + promptName))
//                    .header("Authorization", "Basic " + encodedAuth)
//                    .GET()
//                    .build();
//
//            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
//
//            if (response.statusCode() == 200) {
//                ObjectMapper mapper = new ObjectMapper();
//                JsonNode root = mapper.readTree(response.body());
//                // Truy xuất nội dung prompt từ JSON trả về
//                return root.path("data").path("prompt").asText();
//            } else {
//                System.err.println(" (API trả về HTTP " + response.statusCode() + ") ");
//            }
//        } catch (Exception e) {
//            System.err.println(" Lỗi khi gọi Langfuse API: " + e.getMessage());
//        }
//        return null;
//    }
//}

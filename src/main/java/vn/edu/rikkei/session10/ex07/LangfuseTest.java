package vn.edu.rikkei.session10.ex07;

import com.langfuse.client.LangfuseClient;
import com.langfuse.client.resources.prompts.requests.GetPromptRequest;
import com.langfuse.client.resources.prompts.types.Prompt;
import com.langfuse.client.resources.prompts.types.TextPrompt;

public class LangfuseTest {
    public static void main(String[] args) throws Exception {
        LangfuseClient client = LangfuseClient.builder()
                .url("http://localhost:3000")
                .build();
        
        System.out.println("Fetching prompt...");
        Prompt p = client.prompts().get(GetPromptRequest.builder().name("rikkei-support-prompt").build());
        System.out.println("Prompt class: " + p.getClass().getName());
        if (p instanceof TextPrompt) {
            System.out.println("TextPrompt: " + ((TextPrompt) p).getPrompt());
        }
    }
}

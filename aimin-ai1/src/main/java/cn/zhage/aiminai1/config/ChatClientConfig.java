package cn.zhage.aiminai1.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.ai.deepseek.DeepSeekChatModel;
import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ChatClientConfig {

//    @Bean
//    public ChatClient openAiChatClient(DeepSeekChatModel chatModel) {
//        return ChatClient.create(chatModel);
//    }

    @Bean
    public ChatClient openAiChatClient(OllamaChatModel chatModel) {
        //会话存储方案
        ChatMemory chatMemory = MessageWindowChatMemory.builder().build();

        return ChatClient.builder(chatModel)
                .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory).build())
                .build();

    }
}

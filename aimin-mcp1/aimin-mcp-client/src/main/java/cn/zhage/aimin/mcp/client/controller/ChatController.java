package cn.zhage.aimin.mcp.client.controller;


import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

@RestController
@RequestMapping("/chat")
@RequiredArgsConstructor
public class ChatController {
    private final ChatClient chatClient;
    @GetMapping("/qa")
    public String qa(String msg) {
        return chatClient.prompt(msg)
                .system(msg)
                .call().content();
    }


    @RequestMapping("/qa2") // 流式
    public Flux<String> qa2(String msg) {
        return chatClient.prompt(msg).stream().content();
    }



    @RequestMapping("/callback")
    public String callback(String msg) {

        return "success";
    }


}

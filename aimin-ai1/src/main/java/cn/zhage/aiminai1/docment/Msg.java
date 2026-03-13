package cn.zhage.aiminai1.docment;

import lombok.Data;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.data.mongodb.core.mapping.Document;
import java.util.Date;

@Data
@Document("chat")// 指定集合名称
public class Msg {
    private String text;
    private String conversationId;
    private Date date;
    private String type;

    public Msg() {}

    public Msg(String conversationId, Message message) {
        this.conversationId = conversationId;
        this.text = message.getText();
        this.date = new Date();
        this.type = message.getMessageType().getValue();
    }

    public static Message toMessage(Msg msg) {
        return switch (msg.getType()) {
            case "user" -> new UserMessage(msg.getText());
            case "assistant" -> new AssistantMessage(msg.getText());
            case "system" -> new SystemMessage(msg.getText());
            default -> null;
        };
    }
}

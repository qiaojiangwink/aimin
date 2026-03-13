package cn.zhage.aiminai1.config;

import cn.zhage.aiminai1.docment.Msg;
import cn.zhage.aiminai1.repository.MsgRepository;
import cn.zhage.aiminai1.service.MsgService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.messages.Message;
import org.springframework.stereotype.Component;

import java.util.List;

@RequiredArgsConstructor
@Component
@Slf4j
public class ChatStorageMemory implements ChatMemory {

    private final MsgRepository msgRepository;

    private final MsgService msgService;
    @Override
    public void add(String conversationId, List<Message> messages) {
        for (Message message : messages){
            Msg msg = new Msg(conversationId,message);//有参构造函数 创建一个Msg对象
            log.info("保存数据：{}",msg.getText(),msg.getText());
             msgRepository.save(msg);//保存
        }
    }

    @Override
    public List<Message> get(String conversationId) {
        List<Msg> list = msgService.findByConversationId(conversationId);
        return list.stream().map(Msg::toMessage).toList();

    }

    @Override
    public void clear(String conversationId) {

    }
}

package cn.zhage.aiminai1.service;


import cn.zhage.aiminai1.docment.Msg;
import cn.zhage.aiminai1.repository.MsgRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class MsgService {
    private final MsgRepository msgRepository;

    private final MongoTemplate mongoTemplate;

    public List<Msg> findByConversationId(String conversationId) {
        Query query = new Query();
        query.addCriteria(Criteria.where("conversationId").is(conversationId));
        return mongoTemplate.find(query, Msg.class);

    }
}

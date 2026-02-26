package cn.zhage.aiminai1.repository;

import cn.zhage.aiminai1.docment.Msg;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface MsgRepository extends MongoRepository<Msg, String> {

}

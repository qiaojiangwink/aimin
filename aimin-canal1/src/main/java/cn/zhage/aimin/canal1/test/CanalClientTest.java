package cn.zhage.aimin.canal1.test;


import cn.zhage.aimin.base.Response.model.DrugIndex;
import cn.zhage.aimin.canal1.es.mapper.DrugIndexMapper;
import com.alibaba.otter.canal.client.CanalConnector;
import com.alibaba.otter.canal.client.CanalConnectors;
import com.alibaba.otter.canal.protocol.CanalEntry;
import com.alibaba.otter.canal.protocol.Message;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.google.protobuf.InvalidProtocolBufferException;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.net.InetSocketAddress;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Canal客户端测试类
 *
 * Canal是阿里巴巴开源的MySQL数据库binlog的增量订阅&消费组件
 * 该测试类演示了如何使用Canal客户端连接Canal服务器，订阅MySQL数据库的变更事件
 *
 * @author 渣哥
 */
//@Component  测试类不用注入了
@Slf4j
@RequiredArgsConstructor
public class CanalClientTest {

    CanalConnector connector;

    private final DrugIndexMapper drugIndexMapper;
    Map<String, Class> tableEntityMap;

    @PostConstruct
    public void createConnector() {

        String ip = "154.201.95.199";
        connector = CanalConnectors.newSingleConnector(
                new InetSocketAddress(ip, 11111),
                "example",
                "",
                "");
        connector.connect();
        connector.subscribe("aimin\\..*"); // 实际发送给Canal的是 aimin\..*
        connector.rollback();
    }


    /**
     * Message -> List<Entry> -----CanalEntry.RowChange-----> RowChange -> List<RowData>  -> beforeColumn/afterColumn
     *
     */
    @Scheduled(fixedDelay = 2000L ,initialDelay = 2000L)
    public void receive() throws InvalidProtocolBufferException {
        int batchSize = 1000;
        log.info("开始获取数据...");
        Message message = connector.getWithoutAck(batchSize);
        long batchId = message.getId();
        int size = message.getEntries().size();
        if (batchId != -1 || size > 0) {
            messageHandle(message.getEntries());
        }
        connector.ack(batchId);
    }


    @PreDestroy
    public void disconnect(){
        connector.disconnect();
    }


    private void messageHandle(List<CanalEntry.Entry> entrys) throws InvalidProtocolBufferException {
        for (CanalEntry.Entry entry : entrys) {
            if (entry.getEntryType() == CanalEntry.EntryType.TRANSACTIONBEGIN ||
                    entry.getEntryType() == CanalEntry.EntryType.TRANSACTIONEND) {
                continue;
            }
            entry.getHeader().getTableName();
            CanalEntry.RowChange rowChange = CanalEntry.RowChange.parseFrom(entry.getStoreValue());
            rowDataHandle(rowChange);
        }
    }

    private void rowDataHandle( CanalEntry.RowChange rowChange){
        CanalEntry.EventType eventType = rowChange.getEventType();

        for (CanalEntry.RowData rowData : rowChange.getRowDatasList()) {
            switch (eventType) {
                case INSERT:
                    DrugIndex drugIndex = entityHandle(rowData.getAfterColumnsList());
                    drugIndexMapper.insert(drugIndex);
                    break;
                case UPDATE:
                    DrugIndex drugIndex1 = entityHandle(rowData.getAfterColumnsList());
                    drugIndexMapper.updateById(drugIndex1);
                    break;
                case DELETE:
                    DrugIndex drugIndex2 = entityHandle(rowData.getBeforeColumnsList());
                    drugIndexMapper.deleteById(drugIndex2.getDrugId());
                    break;
            }
        }
    }


    private DrugIndex entityHandle(List<CanalEntry.Column> columns) {
        Map<String, Object> map = new HashMap<>();
        for (CanalEntry.Column column : columns) {
            map.put(column.getName(), column.getValue());
        }
        return convertMapToEntity(map);
    }

    private DrugIndex convertMapToEntity(Map<String, Object> map) {
        ObjectMapper objectMapper = new ObjectMapper();

        objectMapper.setPropertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE);
        objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

        return  objectMapper.convertValue(map, DrugIndex.class);
    }



}

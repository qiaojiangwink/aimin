package cn.zhage.aimin.canal1.test;


import cn.zhage.aimin.base.Response.model.DrugIndex;
import cn.zhage.aimin.canal.client1.annotation.CanalTableMapping;
import cn.zhage.aimin.canal.client1.handler.EntityHandler;
import cn.zhage.aimin.canal1.es.mapper.DrugIndexMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/*
 *
 * @author 渣哥
 */
@Component
@CanalTableMapping("t_drug")
@RequiredArgsConstructor
public class DrugHandler implements EntityHandler<DrugIndex> {

    private final DrugIndexMapper drugIndexMapper;

    @Override
    public void insert(DrugIndex drugIndex) {
        System.out.println(drugIndex.toString());
    }

    @Override
    public void update(DrugIndex before, DrugIndex after) {
        DrugIndex existing = drugIndexMapper.selectById(after.getDrugId());
        if (existing == null) {
            drugIndexMapper.insert(after);
        } else {
            drugIndexMapper.updateById(after);
        }
    }

    @Override
    public void delete(DrugIndex drugIndex) {
        System.out.println(drugIndex.toString());
    }
}


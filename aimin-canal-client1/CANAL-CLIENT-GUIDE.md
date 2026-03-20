# Canal Client 框架完整链路详解（小白版）

> 本文档超详细讲解 `aimin-canal-client1` 这个自定义 Spring Boot Starter 的完整工作流程。
> 每个类、每个注解、每行代码都会解释清楚。点击链接可跳转到对应源码。

---

## 📌 一句话总结：这个项目到底干了什么？

**把「监听 MySQL 变更 → 同步到 ES」这件事，从一坨写死的代码，变成了一个可复用的框架（Starter）。**

之前你在 `CanalClientTest` 里写的代码，所有逻辑都混在一个类里，只能处理 `t_drug` 一张表。
现在这个框架把它拆成了多个层次，你只需要写一个 `DrugHandler` 就能自动处理 `t_drug` 表的同步，再写一个 `OrderHandler` 就能处理 `t_order` 表，**互不干扰、随意扩展**。

---

## 📌 新旧对比：为什么要这么复杂？

### 之前的写法（CanalClientTest —— 一锅炖）

> 源码：[CanalClientTest.java](aimin-canal1/src/main/java/cn/zhage/aimin/canal1/test/CanalClientTest.java)

```
一个类干了所有事：
├── 创建连接（createConnector）      ← 写死了 IP 和端口
├── 定时拉取消息（receive）          ← 写死了 batchSize=1000
├── 解析消息（messageHandle）        ← 写死了只处理 t_drug
├── 判断增删改（rowDataHandle）      ← switch case 写死了 DrugIndex
├── 列数据转实体（entityHandle）     ← 写死了返回 DrugIndex
└── 断开连接（disconnect）
```

**问题**：
- 想监听 `t_order` 表？→ 要复制整个类，改一遍
- 想改连接地址？→ 改代码重新编译
- 想加集群模式？→ 又要改一遍
- **完全不可复用**

### 现在的写法（Canal Client Starter —— 分层架构）

```
你只需要写这么多代码（DrugHandler）：

@Component                              ← 告诉 Spring：这是一个 Bean
@CanalTableMapping("t_drug")            ← 告诉框架：我负责 t_drug 表
public class DrugHandler implements EntityHandler<DrugIndex> {
    void insert(DrugIndex drug)  { ... }  ← MySQL 插入时我怎么做
    void update(before, after)   { ... }  ← MySQL 修改时我怎么做
    void delete(DrugIndex drug)  { ... }  ← MySQL 删除时我怎么做
}

其余的连接、拉取、解析、路由 —— 框架全部自动搞定！
```

---

## 📌 用到的设计模式

这个框架主要用了 **3 个设计模式**，我用生活中的例子来解释：

### 1. 观察者模式（Observer Pattern）

> 就像"订阅微信公众号"

- **被观察者**：MySQL 数据库（通过 Canal 监听变更）
- **观察者**：你写的各个 Handler（DrugHandler、OrderHandler...）
- **通知机制**：MySQL 有变更 → Canal 捕获 → 框架自动调用对应 Handler

你不需要主动去查数据库有没有变化，框架会在有变化时**主动通知你**。

### 2. 模板方法模式（Template Method Pattern）

> 就像"请假流程模板"：流程是固定的（填表→审批→归档），但具体内容每人不同

- **模板**：`AbstractCanalClient` 定义了固定流程：`connect → receive → disconnect`
- **变化点**：只有"怎么创建连接器"不同
  - `SimpleCanalClient`：连一台服务器
  - `ClusterCanalClient`：连多台服务器

### 3. 策略模式 + 路由表

> 就像"快递分拣"：根据地址（表名）分拣到不同的收件人（Handler）

- `EntityHandlerHolder` 维护一张路由表：`{"t_drug" → DrugHandler, "t_order" → OrderHandler}`
- 收到消息后，根据表名查表，找到对应 Handler 处理

---

## 📌 完整数据流转链路（从 MySQL 到你的代码）

```
MySQL 执行了一条 INSERT INTO t_drug ...
        │
        ▼
┌─────────────────────┐
│   Canal Server      │  ← 伪装成 MySQL 从库，实时捕获 binlog
│   （独立部署的服务）  │
└─────────┬───────────┘
          │ TCP 连接（Canal 协议）
          ▼
┌─────────────────────────────────────────────────────────────┐
│  AbstractCanalClient.receive()                              │
│  ① connector.getWithoutAck(batchSize) → 拉取一批 Message    │
│  ② 交给 messageHandler.handle(message) 处理                 │
│  ③ connector.ack(id) → 确认消息已处理                       │
└─────────┬───────────────────────────────────────────────────┘
          │
          ▼
┌─────────────────────────────────────────────────────────────┐
│  MessageHandlerImpl.handle(message)        【第一层：解包】  │
│  ① 检查 message 是否有有效内容（id != -1）                   │
│  ② 遍历 List<Entry>，过滤掉事务标记                         │
│  ③ 从 Entry.Header 取出表名 → "t_drug"                     │
│  ④ 去路由表查找：entityHandlerHolder.get("t_drug")          │
│     → 找到 DrugHandler                                      │
│  ⑤ 反序列化得到 RowChange，获取操作类型和行数据列表           │
│  ⑥ 遍历每条 RowData → 交给 rowDataHandler                  │
└─────────┬───────────────────────────────────────────────────┘
          │
          ▼
┌─────────────────────────────────────────────────────────────┐
│  RowDataHandlerImpl.handle(rowData, eventType, handler)     │
│                                          【第二层：转换】    │
│  根据 eventType 分支：                                       │
│  ├─ INSERT → 取 afterColumns → buildEntity() 转实体         │
│  │          → 调用 handler.insert(entity)                   │
│  ├─ UPDATE → 取 before + after → 各转一个实体               │
│  │          → 调用 handler.update(before, after)            │
│  └─ DELETE → 取 beforeColumns → buildEntity() 转实体        │
│             → 调用 handler.delete(entity)                   │
└─────────┬───────────────────────────────────────────────────┘
          │
          ▼
┌─────────────────────────────────────────────────────────────┐
│  DrugHandler.insert(DrugIndex drugIndex)   【第三层：业务】  │
│  → 你写的代码！比如：drugIndexMapper.insert(drugIndex)      │
│  → 数据同步到 Elasticsearch 完成！                          │
└─────────────────────────────────────────────────────────────┘
```

---

## 📌 Canal 消息结构（从外到内）

Canal 发过来的消息是层层嵌套的，就像快递一样：

```
Message（一整个快递箱 —— 一批消息）
  │
  ├── Entry 1（一个包裹 —— 一条变更记录）
  │     ├── Header（快递单 —— 包含数据库名、表名等信息）
  │     │     └── tableName = "t_drug"
  │     └── StoreValue（包裹内容 —— 二进制 Protobuf 编码）
  │           └── RowChange（拆开包装后的内容）
  │                 ├── eventType = INSERT / UPDATE / DELETE
  │                 └── List<RowData>（影响的每一行）
  │                       ├── beforeColumns = [被修改/删除前的字段值]
  │                       └── afterColumns  = [新插入/修改后的字段值]
  │
  ├── Entry 2（另一个包裹，可能是另一张表的变更）
  │     └── ...
  │
  └── Entry 3（事务标记，如 TRANSACTIONBEGIN / TRANSACTIONEND）
        └── 框架自动过滤掉，不处理
```

---

## 📌 Spring Boot 自动配置启动流程

当你的 `aimin-canal1` 项目引入 `aimin-canal-client1` 依赖后，**不需要写任何配置类**，框架自动启动：

### 启动顺序图

```
Spring Boot 启动
    │
    ▼
读取 META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports
    │  ← 这个文件告诉 Spring Boot 要自动加载哪些配置类
    │  内容：
    │    SimpleCanalClientAutoConfiguration
    │    ClusterCanalClientAutoConfiguration
    │    CanalSchedulerAutoConfiguration
    ▼
检查条件注解，决定激活哪个配置类
    │
    ├── canal.mode=simple（或不配置）
    │     → 激活 SimpleCanalClientAutoConfiguration
    │
    ├── canal.mode=cluster
    │     → 激活 ClusterCanalClientAutoConfiguration
    │
    └── 不管哪种模式，都激活 CanalSchedulerAutoConfiguration（定时任务线程池）
    │
    ▼
以 Simple 模式为例，按依赖关系创建 Bean：
    │
    ├── ① EntityHandlerHolder（路由表）
    │     ← Spring 自动收集所有 EntityHandler Bean（如 DrugHandler）
    │     ← @PostConstruct init() → 扫描注解建立 "t_drug" → DrugHandler 映射
    │
    ├── ② RowDataHandlerImpl（行数据处理器）
    │
    ├── ③ MessageHandlerImpl（消息处理器）
    │     ← 依赖 ① 和 ②
    │
    └── ④ SimpleCanalClient（Canal 客户端）
          ← 依赖 CanalProperties（yml配置）和 ③
          ← @PostConstruct connect() → 建立与 Canal Server 的连接
          ← @Scheduled receive() → 每2秒拉取一次数据

至此，框架启动完成，开始自动同步数据！
```

---

## 📌 每个文件详细讲解

### 📁 项目结构

```
aimin-canal-client1/                          ← 这是一个独立的 Spring Boot Starter
├── pom.xml                                   ← Maven 依赖配置
├── src/main/java/cn/zhage/aimin/canal/client1/
│   ├── annotation/
│   │   └── CanalTableMapping.java            ← 自定义注解：绑定表名
│   ├── config/
│   │   └── CanalProperties.java              ← 配置类：读取 yml 配置
│   ├── handler/
│   │   ├── EntityHandler.java                ← 接口：你需要实现的（观察者）
│   │   ├── MessageHandler.java               ← 接口：消息处理（第一层）
│   │   ├── RowDataHandler.java               ← 接口：行数据处理（第二层）
│   │   └── impl/
│   │       ├── MessageHandlerImpl.java        ← 实现：解包 Message
│   │       └── RowDataHandlerImpl.java        ← 实现：判断增删改，转实体
│   ├── client/
│   │   ├── CanalClient.java                  ← 接口：客户端规范
│   │   ├── AbstractCanalClient.java           ← 抽象类：公共逻辑（模板方法）
│   │   ├── SimpleCanalClient.java             ← 实现：单节点连接
│   │   └── ClusterCanalClient.java            ← 实现：集群连接
│   ├── autoconfigure/
│   │   ├── SimpleCanalClientAutoConfiguration.java   ← 自动配置：Simple模式
│   │   ├── ClusterCanalClientAutoConfiguration.java  ← 自动配置：Cluster模式
│   │   └── CanalSchedulerAutoConfiguration.java      ← 自动配置：定时任务线程池
│   └── EntityHandlerHolder.java               ← 路由表：表名→Handler映射
└── src/main/resources/
    └── META-INF/spring/
        └── org.springframework.boot.autoconfigure.AutoConfiguration.imports
                                               ← Spring Boot 自动配置注册文件
```

---

### 1. CanalTableMapping.java —— 自定义注解

> 源码：[CanalTableMapping.java](src/main/java/cn/zhage/aimin/canal/client1/annotation/CanalTableMapping.java)

**一句话**：贴在 Handler 类上，告诉框架"这个 Handler 负责哪张 MySQL 表"。

```java
@Target(ElementType.TYPE)              // 只能贴在【类】上
@Retention(RetentionPolicy.RUNTIME)    // 运行时仍然保留，框架启动时能读到
public @interface CanalTableMapping {
    String value();                    // 表名，如 "t_drug"
}
```

**注解知识补充**：
| 注解 | 含义 | 为什么需要 |
|------|------|-----------|
| `@Target(ElementType.TYPE)` | 这个注解只能放在类上 | 防止你不小心放在方法或字段上 |
| `@Retention(RetentionPolicy.RUNTIME)` | 运行时保留 | 框架需要在程序运行时通过反射读取这个注解 |

**使用示例**：
```java
@CanalTableMapping("t_drug")   // 意思：DrugHandler 负责监听 t_drug 表
public class DrugHandler implements EntityHandler<DrugIndex> { ... }
```

---

### 2. EntityHandler.java —— 业务处理器接口（你需要实现的！）

> 源码：[EntityHandler.java](src/main/java/cn/zhage/aimin/canal/client1/handler/EntityHandler.java)

**一句话**：定义了 insert/update/delete 三个方法，你实现这个接口就能响应 MySQL 的增删改事件。

```java
public interface EntityHandler<T> {    // T = 你的实体类，如 DrugIndex
    void insert(T t);                  // MySQL INSERT 时被调用
    void update(T before, T after);    // MySQL UPDATE 时被调用（before=旧数据, after=新数据）
    void delete(T t);                  // MySQL DELETE 时被调用
}
```

**这就是观察者模式中的"观察者"接口**。你的每个 Handler 就是一个观察者，框架在 MySQL 有变更时通知你。

---

### 3. EntityHandlerHolder.java —— 路由表（快递分拣中心）

> 源码：[EntityHandlerHolder.java](src/main/java/cn/zhage/aimin/canal/client1/EntityHandlerHolder.java)

**一句话**：维护"表名 → Handler"的映射关系，收到消息时根据表名找到对应的 Handler。

**关键字段**：
```java
// 路由表：key=表名, value=Handler
// 例如：{"t_drug" → DrugHandler, "t_order" → OrderHandler}
private final Map<String, EntityHandler<?>> entityHandlerMap = new ConcurrentHashMap<>();

// Spring 自动注入的所有 Handler 列表
private final List<EntityHandler<?>> entityHandlerList;
```

**关键方法**：
```java
@PostConstruct  // Spring 创建完这个 Bean 后自动调用
public void init() {
    // 遍历所有 Handler
    for (EntityHandler<?> handler : entityHandlerList) {
        // 读取类上的 @CanalTableMapping 注解
        CanalTableMapping annotation = handler.getClass().getAnnotation(CanalTableMapping.class);
        // 取出表名，存入路由表
        entityHandlerMap.put(annotation.value(), handler);
        // 例如：put("t_drug", DrugHandler实例)
    }
}
```

**注解知识补充**：
| 注解 | 含义 |
|------|------|
| `@PostConstruct` | Bean 创建完毕、依赖注入完成后，Spring 自动调用此方法。相当于"初始化回调" |

---

### 4. CanalClient.java —— 客户端接口（顶层规范）

> 源码：[CanalClient.java](src/main/java/cn/zhage/aimin/canal/client1/client/CanalClient.java)

**一句话**：规定 Canal 客户端必须有这 4 个方法，不管你是单节点还是集群。

```java
public interface CanalClient {
    CanalConnector createConnector();  // 创建连接器（怎么连由子类决定）
    void connect();                    // 建立连接 + 订阅监听
    void receive();                    // 定时拉取数据
    void disconnect();                 // 断开连接
}
```

**生命周期**：
```
应用启动 → createConnector() → connect() → receive()×N次（定时循环）→ disconnect() → 应用关闭
```

---

### 5. AbstractCanalClient.java —— 抽象基类（模板方法）

> 源码：[AbstractCanalClient.java](src/main/java/cn/zhage/aimin/canal/client1/client/AbstractCanalClient.java)

**一句话**：把 connect/receive/disconnect 的通用逻辑都写好了，子类只需要实现 `createConnector()`。

**connect() —— 建立连接**：
```java
@PostConstruct                           // Spring 创建完 Bean 后自动调用
public void connect() {
    connector = createConnector();       // 调用子类实现（单节点 or 集群）
    connector.connect();                 // 建立 TCP 连接
    connector.subscribe("aimin\\..*");   // 订阅要监听的表（正则表达式）
    connector.rollback();                // 回滚未确认消息，防止丢数据
}
```

**receive() —— 定时拉取数据**：
```java
@Scheduled(initialDelayString = "${canal.initialDelay:2000}",  // 启动后2秒开始
           fixedDelayString = "${canal.fixedDelay:2000}")       // 之后每2秒执行一次
public void receive() {
    Message message = connector.getWithoutAck(batchSize);  // ① 拉取（不自动确认）
    messageHandler.handle(message);                         // ② 处理消息
    connector.ack(message.getId());                         // ③ 手动确认
}
```

> **为什么先拉取再手动 ack？**
> 如果处理到一半程序崩溃了，因为没有 ack，Canal Server 会保留这批消息。
> 下次重启后会重新拉取，**保证数据不丢失**。

**disconnect() —— 断开连接**：
```java
@PreDestroy                    // 应用关闭时 Spring 自动调用
public void disconnect() {
    connector.disconnect();    // 释放 TCP 连接
}
```

**formatAddress() —— 解析地址**：
```java
// "127.0.0.1:11111" → [InetSocketAddress(127.0.0.1, 11111)]
// "192.168.1.1:11111,192.168.1.2:11111" → [地址1, 地址2]
```

**注解知识补充**：
| 注解 | 含义 |
|------|------|
| `@PostConstruct` | Bean 初始化完后自动调用（只调用一次） |
| `@PreDestroy` | Bean 销毁前自动调用（应用关闭时） |
| `@Scheduled` | 定时任务，按指定间隔自动重复执行 |
| `@Slf4j` | Lombok 注解，自动生成 `log` 对象，用于打印日志 |

---

### 6. SimpleCanalClient.java —— 单节点客户端

> 源码：[SimpleCanalClient.java](src/main/java/cn/zhage/aimin/canal/client1/client/SimpleCanalClient.java)

**一句话**：只连一台 Canal Server，适合开发环境。

```java
public class SimpleCanalClient extends AbstractCanalClient {

    @Override
    public CanalConnector createConnector() {
        List<InetSocketAddress> addresses = formatAddress();  // 解析配置中的地址
        return CanalConnectors.newSingleConnector(
                addresses.getFirst(),              // 只取第一个地址
                canalProperties.getDestination(),  // Canal 实例名，如 "example"
                canalProperties.getUsername(),      // 用户名（通常为空）
                canalProperties.getPassword());     // 密码（通常为空）
    }
}
```

**和之前 CanalClientTest 里的创建连接方式完全一样**，只是从写死的代码变成了读配置。

---

### 7. ClusterCanalClient.java —— 集群客户端

> 源码：[ClusterCanalClient.java](src/main/java/cn/zhage/aimin/canal/client1/client/ClusterCanalClient.java)

**一句话**：连多台 Canal Server，任意一台挂了自动切换，适合生产环境。

```java
public class ClusterCanalClient extends AbstractCanalClient {

    @Override
    public CanalConnector createConnector() {
        List<InetSocketAddress> addresses = formatAddress();  // 解析所有地址
        return CanalConnectors.newClusterConnector(
                addresses,                          // 传入所有节点地址
                canalProperties.getDestination(),
                canalProperties.getUsername(),
                canalProperties.getPassword());
    }
}
```

**区别只有一行**：`newSingleConnector` → `newClusterConnector`，传入地址列表而不是单个地址。

---

### 8. MessageHandlerImpl.java —— 消息处理器（第一层：解包）

> 源码：[MessageHandlerImpl.java](src/main/java/cn/zhage/aimin/canal/client1/handler/impl/MessageHandlerImpl.java)

**一句话**：拆开 Message 包裹，找到每条变更对应的表名和 Handler，再交给下一层处理。

```java
public void handle(Message message) {
    // ① 检查是否有有效内容
    if (id != -1 || size > 0) {
        for (CanalEntry.Entry entry : entries) {
            // ② 过滤事务标记（只处理真正的数据变更）
            if (entry.getEntryType() != TRANSACTIONBEGIN && entry.getEntryType() != TRANSACTIONEND) {
                // ③ 取表名，查路由表找 Handler
                String tableName = entry.getHeader().getTableName();         // → "t_drug"
                EntityHandler<?> handler = entityHandlerHolder.get(tableName); // → DrugHandler

                // ④ 反序列化得到 RowChange
                RowChange rowChange = RowChange.parseFrom(entry.getStoreValue());

                // ⑤ 获取操作类型 + 遍历行数据
                EventType eventType = rowChange.getEventType();  // → INSERT
                for (RowData rowData : rowChange.getRowDatasList()) {
                    // ⑥ 交给下一层处理
                    rowDataHandler.handle(rowData, eventType, handler);
                }
            }
        }
    }
}
```

**对比 CanalClientTest**：这就是之前 `messageHandle()` + `rowDataHandle()` 的逻辑，
但加了**路由表查找**（之前是写死只处理 DrugIndex）。

---

### 9. RowDataHandlerImpl.java —— 行数据处理器（第二层：转换+分发）

> 源码：[RowDataHandlerImpl.java](src/main/java/cn/zhage/aimin/canal/client1/handler/impl/RowDataHandlerImpl.java)

**一句话**：判断是增/删/改，把 Canal 原始列数据转成 Java 实体对象，调用你写的 Handler 方法。

```java
public <T> void handle(RowData rowData, EventType eventType, EntityHandler<T> handler) {
    switch (eventType) {
        case INSERT:
            // 新增：只有 afterColumns（新增前没有数据）
            T entity = buildEntity(handler, rowData.getAfterColumnsList());
            handler.insert(entity);         // → 调用 DrugHandler.insert()
            break;
        case UPDATE:
            // 修改：before（旧值）+ after（新值）都有
            T before = buildEntity(handler, rowData.getBeforeColumnsList());
            T after  = buildEntity(handler, rowData.getAfterColumnsList());
            handler.update(before, after);  // → 调用 DrugHandler.update()
            break;
        case DELETE:
            // 删除：只有 beforeColumns（删了就没了）
            T deleted = buildEntity(handler, rowData.getBeforeColumnsList());
            handler.delete(deleted);        // → 调用 DrugHandler.delete()
            break;
    }
}
```

---

### 10. RowDataHandler.java —— buildEntity() 默认方法（数据转换核心）

> 源码：[RowDataHandler.java](src/main/java/cn/zhage/aimin/canal/client1/handler/RowDataHandler.java)

**一句话**：把 Canal 原始列数据（List\<Column\>）转成你的 Java 实体对象（如 DrugIndex）。

```java
default <T> T buildEntity(EntityHandler<T> handler, List<Column> columns) {

    // 第1步：通过反射获取 Handler 泛型的真实类型
    // DrugHandler implements EntityHandler<DrugIndex> → 得到 DrugIndex.class
    ResolvableType type = ResolvableType.forClass(handler.getClass());
    Class<?> clazz = type.getInterfaces()[0].getGeneric(0).resolve();

    // 第2步：把 Canal 列列表转成 Map
    // [{name="drug_name", value="阿莫西林"}, {name="price", value="5.5"}]
    //   → {"drug_name": "阿莫西林", "price": "5.5"}
    Map<String, Object> map = new HashMap<>();
    for (Column column : columns) {
        map.put(column.getName(), column.getValue());
    }

    // 第3步：用 Jackson 把 Map 转成实体对象
    ObjectMapper mapper = new ObjectMapper();
    mapper.setPropertyNamingStrategy(SNAKE_CASE);              // drug_name → drugName（下划线转驼峰）
    mapper.configure(FAIL_ON_UNKNOWN_PROPERTIES, false);       // 多余字段不报错
    return (T) mapper.convertValue(map, clazz);                // → 返回 DrugIndex 对象
}
```

**对比 CanalClientTest**：这就是之前 `entityHandle()` + `convertMapToEntity()` 的逻辑，
但用了反射自动获取实体类型（之前是写死 `DrugIndex.class`）。

**什么是 `default` 方法？**
Java 8+ 接口可以有默认实现。所有实现类直接继承这个方法，不需要重写。

---

### 11. CanalProperties.java —— 配置属性类

> 源码：[CanalProperties.java](src/main/java/cn/zhage/aimin/canal/client1/config/CanalProperties.java)

**一句话**：把 `application.yml` 里 `canal.*` 开头的配置自动绑定到这个类的字段上。

```yaml
# application.yml 配置
canal:
  address: 154.201.95.199:11111     → CanalProperties.address
  destination: example              → CanalProperties.destination
  subscribe: aimin\..*              → CanalProperties.subscribe
  batch-size: 1000                  → CanalProperties.batchSize
  timeout: 1000                     → CanalProperties.timeout
  mode: simple                      → CanalProperties.mode
```

**注解知识补充**：
| 注解 | 含义 |
|------|------|
| `@ConfigurationProperties(prefix = "canal")` | 把 yml 中 `canal.*` 前缀的配置自动绑定到类字段 |
| `@Data` | Lombok 注解，自动生成 getter/setter/toString 等方法 |

---

### 12. SimpleCanalClientAutoConfiguration.java —— 自动配置（Simple模式）

> 源码：[SimpleCanalClientAutoConfiguration.java](src/main/java/cn/zhage/aimin/canal/client1/autoconfigure/SimpleCanalClientAutoConfiguration.java)

**一句话**：Spring Boot Starter 的核心入口，引入依赖后自动注册所有 Bean。

```java
@AutoConfiguration                                          // 标记为自动配置类
@EnableConfigurationProperties(CanalProperties.class)       // 启用 yml 配置绑定
@ConditionalOnBean(value = {EntityHandler.class})           // 必须有 Handler 才激活
@ConditionalOnProperty(value = "canal.mode",
    havingValue = "simple", matchIfMissing = true)          // mode=simple 或不配置时激活
public class SimpleCanalClientAutoConfiguration {

    @Bean  // 注册 SimpleCanalClient
    public CanalClient simpleCanalClient(...) { ... }

    @Bean  // 注册 MessageHandlerImpl
    public MessageHandler<Message> messageHandler(...) { ... }

    @Bean  // 注册 EntityHandlerHolder（路由表）
    public EntityHandlerHolder entityHandlerHolder(...) { ... }

    @Bean  // 注册 RowDataHandlerImpl
    public RowDataHandler<CanalEntry.RowData> rowDataHandler() { ... }
}
```

**注解知识补充**：
| 注解 | 含义 |
|------|------|
| `@AutoConfiguration` | Spring Boot 2.7+ 的自动配置注解（替代 `@Configuration`） |
| `@EnableConfigurationProperties` | 启用配置属性绑定，让 `@ConfigurationProperties` 生效 |
| `@ConditionalOnBean` | **条件装配**：只有当容器中存在指定类型的 Bean 时，才激活这个配置类 |
| `@ConditionalOnProperty` | **条件装配**：只有当指定配置项满足条件时，才激活 |
| `matchIfMissing = true` | 如果这个配置项不存在，也视为满足条件（默认激活） |
| `@Bean` | 告诉 Spring：这个方法的返回值是一个 Bean，注册到容器中 |

---

### 13. CanalSchedulerAutoConfiguration.java —— 定时任务线程池配置

> 源码：[CanalSchedulerAutoConfiguration.java](src/main/java/cn/zhage/aimin/canal/client1/autoconfigure/CanalSchedulerAutoConfiguration.java)

**一句话**：为 `@Scheduled` 定时任务（receive方法）提供一个专用的线程池，支持虚拟线程。

```java
@AutoConfiguration
@EnableScheduling                    // 启用 Spring 的 @Scheduled 定时任务功能
@ConditionalOnProperty(value = "canal.scheduler.enabled",
    havingValue = "true", matchIfMissing = true)
public class CanalSchedulerAutoConfiguration {

    @Bean
    @Primary                          // 有多个 TaskScheduler 时优先用这个
    @ConditionalOnMissingBean         // 容器中没有 TaskScheduler 时才创建（不覆盖用户自定义的）
    public TaskScheduler canalTaskScheduler(CanalProperties canalProperties) {
        ThreadPoolTaskScheduler scheduler = new ThreadPoolTaskScheduler();
        scheduler.setVirtualThreads(config.isVirtualThreads());  // 是否用虚拟线程
        scheduler.setPoolSize(poolSize);                          // 线程池大小
        scheduler.setWaitForTasksToCompleteOnShutdown(true);      // 优雅关闭
        return scheduler;
    }
}
```

**注解知识补充**：
| 注解 | 含义 |
|------|------|
| `@EnableScheduling` | **必须加！** 没有它，`@Scheduled` 注解不会生效 |
| `@Primary` | 当容器中有多个同类型 Bean 时，默认注入标记了 `@Primary` 的那个 |
| `@ConditionalOnMissingBean` | 容器中没有这个类型的 Bean 时才创建，避免冲突 |

---

### 14. AutoConfiguration.imports —— 自动配置注册文件

> 源码：[AutoConfiguration.imports](src/main/resources/META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports)

```
cn.zhage.aimin.canal.client1.autoconfigure.SimpleCanalClientAutoConfiguration
cn.zhage.aimin.canal.client1.autoconfigure.ClusterCanalClientAutoConfiguration
cn.zhage.aimin.canal.client1.autoconfigure.CanalSchedulerAutoConfiguration
```

**一句话**：告诉 Spring Boot "引入这个 jar 包后，请自动加载这三个配置类"。

这就是 **Spring Boot Starter 的注册机制**：
- Spring Boot 启动时会扫描所有 jar 包中的这个文件
- 把里面列出的类当做自动配置类加载
- 再结合 `@Conditional*` 条件注解决定哪些真正激活

---

## 📌 DrugHandler.java 详解 —— 你需要写的唯一代码

> 源码：[DrugHandler.java](../aimin-canal1/src/main/java/cn/zhage/aimin/canal1/test/DrugHandler.java)

```java
@Component                              // ① 告诉 Spring：把我注册为 Bean
@CanalTableMapping("t_drug")            // ② 告诉框架：我负责监听 MySQL 的 t_drug 表
@RequiredArgsConstructor                 // ③ Lombok：自动生成包含 final 字段的构造函数
public class DrugHandler implements EntityHandler<DrugIndex> {
                                        // ④ 实现 EntityHandler 接口，泛型 = DrugIndex（ES 实体）

    private final DrugIndexMapper drugIndexMapper;
                                        // ⑤ ES 操作工具（Easy-ES 提供），通过构造函数注入

    @Override
    public void insert(DrugIndex drugIndex) {
        // ⑥ MySQL 执行 INSERT INTO t_drug 时，框架自动调用此方法
        // drugIndex 已经被框架自动转换好了（从 Canal 列数据 → DrugIndex 对象）
        System.out.println(drugIndex.toString());
        // TODO: 这里应该写 drugIndexMapper.insert(drugIndex); 同步到 ES
    }

    @Override
    public void update(DrugIndex before, DrugIndex after) {
        // ⑦ MySQL 执行 UPDATE t_drug 时，框架自动调用此方法
        // before = 修改前的数据，after = 修改后的数据
        drugIndexMapper.updateById(after);  // 用修改后的数据更新 ES
    }

    @Override
    public void delete(DrugIndex drugIndex) {
        // ⑧ MySQL 执行 DELETE FROM t_drug 时，框架自动调用此方法
        System.out.println(drugIndex.toString());
        // TODO: 这里应该写 drugIndexMapper.deleteById(drugIndex.getId()); 从 ES 删除
    }
}
```

**注解逐个解释**：
| 注解 | 含义 | 为什么需要 |
|------|------|-----------|
| `@Component` | 把这个类注册为 Spring Bean | 不加的话 Spring 不知道有这个类，EntityHandlerHolder 也收集不到它 |
| `@CanalTableMapping("t_drug")` | 自定义注解，绑定 MySQL 表名 | 框架通过这个注解知道"DrugHandler 负责 t_drug 表" |
| `@RequiredArgsConstructor` | Lombok 注解，自动生成构造函数 | 等价于手写 `public DrugHandler(DrugIndexMapper mapper) { this.drugIndexMapper = mapper; }` |
| `implements EntityHandler<DrugIndex>` | 实现框架的接口 | 框架通过这个接口统一管理所有 Handler |

---

## 📌 想新增监听一张表？只需 3 步！

假设你要监听 `t_order` 表，同步到 ES 的 `OrderIndex`：

```java
// 第1步：创建实体类（如果还没有）
public class OrderIndex {
    private Long orderId;
    private String orderNo;
    private BigDecimal amount;
    // ...
}

// 第2步：创建 Handler（就这么简单！）
@Component
@CanalTableMapping("t_order")           // 绑定 t_order 表
public class OrderHandler implements EntityHandler<OrderIndex> {

    private final OrderIndexMapper orderIndexMapper;

    @Override
    public void insert(OrderIndex order) {
        orderIndexMapper.insert(order);
    }

    @Override
    public void update(OrderIndex before, OrderIndex after) {
        orderIndexMapper.updateById(after);
    }

    @Override
    public void delete(OrderIndex order) {
        orderIndexMapper.deleteById(order.getOrderId());
    }
}

// 第3步：确保 yml 里的 subscribe 包含 t_order 表（已经是 aimin\..*，所有表都监听了）
```

**对比之前**：如果用 CanalClientTest 的写法，你需要复制整个类再改一遍。现在只要 20 行代码。

---

## 📌 完整执行时序（以 MySQL INSERT 为例）

```
时间线 →→→→→→→→→→→→→→→→→→→→→→→→→→→→→→→→→→→→→→→→→→

【启动阶段】
1. Spring Boot 启动
2. 加载 SimpleCanalClientAutoConfiguration
3. 创建 EntityHandlerHolder Bean
   → Spring 注入 [DrugHandler]
   → @PostConstruct init() → 建立路由表 {"t_drug" → DrugHandler}
4. 创建 RowDataHandlerImpl Bean
5. 创建 MessageHandlerImpl Bean
6. 创建 SimpleCanalClient Bean
   → @PostConstruct connect()
   → createConnector() → 创建单节点连接器
   → connector.connect() → TCP 连接到 Canal Server
   → connector.subscribe("aimin\\..*") → 订阅监听
   → connector.rollback() → 回滚未确认消息

【运行阶段 —— 每2秒重复】
7. @Scheduled 触发 receive()
8. connector.getWithoutAck(1000) → 拉取消息
   → 假设 MySQL 执行了：INSERT INTO t_drug(drug_name, price) VALUES('阿莫西林', 5.5)
   → Canal Server 推送 Message

9. MessageHandlerImpl.handle(message)
   → 遍历 Entry，过滤事务标记
   → 取表名 "t_drug"
   → 查路由表 → 找到 DrugHandler
   → 反序列化得到 RowChange（eventType=INSERT）
   → 遍历 RowData

10. RowDataHandlerImpl.handle(rowData, INSERT, DrugHandler)
    → 取 afterColumns: [{drug_name, 阿莫西林}, {price, 5.5}]
    → buildEntity():
      - 反射获取泛型 → DrugIndex.class
      - 列转 Map → {"drug_name": "阿莫西林", "price": "5.5"}
      - Jackson 转实体 → DrugIndex(drugName="阿莫西林", price=5.5)
    → 调用 DrugHandler.insert(drugIndex)

11. DrugHandler.insert(drugIndex)
    → 你的业务代码：同步到 ES

12. connector.ack(id) → 确认消息处理完成

【关闭阶段】
13. 应用关闭
    → @PreDestroy disconnect()
    → connector.disconnect() → 释放连接
```

---

## 📌 yml 配置完整说明

```yaml
canal:
  address: 154.201.95.199:11111    # Canal Server 地址（集群用逗号分隔多个）
  destination: example              # Canal 实例名（对应 Canal Server 的配置）
  subscribe: aimin\..*              # 监听哪些库表（正则：aimin库的所有表）
  batch-size: 1000                  # 每次拉取最大消息数
  timeout: 1000                     # 拉取超时时间（毫秒）
  mode: simple                      # simple=单节点, cluster=集群
  initialDelay: 1000                # 启动后多久开始第一次拉取（毫秒）
  fixedDelay: 1000                  # 每次拉取间隔（毫秒）
  scheduler:                        # 定时任务线程池配置
    enabled: true                   # 是否启用
    virtual-threads: false          # 是否用虚拟线程（Java 19+）
    pool-size: 8                    # 线程池大小
    thread-name-prefix: Canal-      # 线程名前缀
```

---

## 📌 总结：类之间的关系图

```
┌──────────────────────────────────────────────────────────────────┐
│                    你的项目（aimin-canal1）                       │
│                                                                  │
│  ┌──────────────────┐                                           │
│  │   DrugHandler    │  ← 你写的！实现 EntityHandler<DrugIndex>  │
│  │ @CanalTableMapping("t_drug")                                 │
│  └────────┬─────────┘                                           │
│           │ 实现                                                 │
├───────────┼──────────────────────────────────────────────────────┤
│           │         框架（aimin-canal-client1）                   │
│           ▼                                                      │
│  ┌─────────────────┐    注册到    ┌──────────────────────┐      │
│  │  EntityHandler  │  ────────→   │ EntityHandlerHolder  │      │
│  │    （接口）      │              │  {"t_drug"→DrugHandler}│     │
│  └─────────────────┘              └──────────┬───────────┘      │
│                                              │ 被查询            │
│                                              ▼                   │
│  ┌──────────────────┐  调用   ┌──────────────────────────┐      │
│  │ RowDataHandlerImpl│ ←────  │  MessageHandlerImpl      │      │
│  │ （转换+分发）      │        │  （解包+路由）             │      │
│  └──────────────────┘         └──────────┬───────────────┘      │
│                                          │ 被调用                │
│                                          ▼                       │
│                               ┌──────────────────────────┐      │
│                               │  AbstractCanalClient     │      │
│                               │  connect/receive/disconnect│    │
│                               └──────────┬───────────────┘      │
│                                          │ 继承                  │
│                                ┌─────────┴─────────┐            │
│                                ▼                   ▼             │
│                     ┌──────────────┐    ┌────────────────┐      │
│                     │SimpleCanalClient│ │ClusterCanalClient│    │
│                     │（单节点）       │  │（集群）          │     │
│                     └──────────────┘    └────────────────┘      │
│                                                                  │
│  ┌─────────────────────────────────────────────────┐            │
│  │  SimpleCanalClientAutoConfiguration             │            │
│  │  / ClusterCanalClientAutoConfiguration          │            │
│  │  → 自动创建并组装上面所有 Bean                    │            │
│  └─────────────────────────────────────────────────┘            │
└──────────────────────────────────────────────────────────────────┘
```

---

**🎉 现在你应该理解了：框架帮你把"脏活累活"都封装好了，你只需要写 Handler 专注业务逻辑！**

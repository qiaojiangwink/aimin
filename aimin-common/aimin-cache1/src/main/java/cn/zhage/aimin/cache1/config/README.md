# aimin-cache1 二级缓存模块文档

## 一、模块是什么，解决什么问题？

### 缓存是什么？

程序查询数据库是很慢的操作，就像每次想知道一本书的内容都要跑去图书馆查一样。
**缓存**就是把查到的数据临时存在一个更快的地方，下次再要的时候直接拿，不用再跑图书馆。

### 为什么需要二级缓存？

单独用一种缓存都有缺点：

- **只用本地内存（Caffeine）**：速度极快，但每台服务器各自存一份，互不知道。A服务器更新了数据，B服务器的内存里还是旧数据。而且服务器一重启，缓存全没了。
- **只用 Redis**：多台服务器共享同一份数据，不会出现数据不一致。但 Redis 是网络访问，比直接读内存慢。

**二级缓存** 就是把两者结合：

> 先查本地内存（快），没有再查 Redis（共享），再没有才去查数据库。
> 写数据时，同时写本地内存和 Redis，并广播通知其他服务器清掉旧的本地缓存。

---

## 二、不自己写，直接用 Spring 默认的能不能实现二级缓存？

### 答案：可以，但很麻烦，且有明显局限。

Spring 官方并没有提供开箱即用的"本地内存 + Redis"二级缓存方案。

如果不自己写，通常有以下几种做法：

---

### 方案一：直接用 Spring Cache + Caffeine（单级本地缓存）

最简单，引入 Caffeine 依赖，配置一下就行。

**缺点：**
- 只有本地内存，多台服务器之间缓存完全独立，数据容易不一致。
- 服务重启后缓存全部丢失，第一批请求全部打到数据库（缓存雪崩风险）。
- 无法在分布式环境下使用。

---

### 方案二：直接用 Spring Cache + Redis（单级 Redis 缓存）

引入 spring-boot-starter-data-redis，用 Redis 作为缓存后端。

**缺点：**
- 每次读缓存都要走网络请求 Redis，比读本地内存慢几十倍甚至上百倍。
- 高并发下 Redis 压力大，网络延迟会直接影响接口响应速度。

---

### 方案三：用第三方库 J2Cache / Jetcache

市面上有现成的二级缓存框架，如 J2Cache（码云开源）或阿里的 JetCache。

**缺点：**
- 引入额外依赖，版本兼容问题多。
- 配置项繁杂，学习成本高。
- 对项目侵入性强，迁移成本大。
- J2Cache 社区活跃度已下降，长期维护有风险。

---

### 方案四：自己实现（即本模块 aimin-cache1）

自己继承 Spring Cache 的抽象接口，实现一套本地内存 + Redis 的二级缓存。

**优点：**
- 完全掌控逻辑，按需定制。
- 集成进 Spring Cache 体系，`@Cacheable`、`@CacheEvict`、`@CachePut` 注解照常用，业务代码零改动。
- 代码量不大，逻辑清晰，便于维护。
- 多服务器一致性通过 Redis 发布订阅自动同步。

**缺点（也是当前模块待完善的地方）：**
- 需要自己维护代码。
- 部分功能（如 `@CacheEvict` 的 evict 逻辑）尚未完整实现（见后文）。

---

## 三、和 Spring 默认实现的核心区别对比

| 对比维度 | Spring 默认 Caffeine | Spring 默认 Redis | aimin-cache1（本模块） |
|---|---|---|---|
| 缓存层数 | 1层（本地内存） | 1层（Redis） |  2层（本地 + Redis） |
| 读取速度 | 极快（纳秒级） | 较慢（毫秒级，网络） | 优先走本地，极快 |
| 多服务器共享 | 不支持 | 支持 | 支持（Redis 层共享） |
| 数据一致性 | 无法保证 | 天然一致 | 通过 Redis 广播同步 |
| 重启后数据 | 全部丢失 | 保留 | Redis 层保留 |
| 配置复杂度 | 简单 | 简单 | 中等 |
| 业务代码改动 | 无 | 无 | **无**（注解照常用） |
| 空值缓存防穿透 | 需手动处理 | 需手动处理 | 内置支持 |

---

## 四、模块整体架构

```
其他服务/业务代码
        │
        │  使用 @Cacheable / @CachePut / @CacheEvict 注解
        ▼
AiminCacheManager          ← 缓存总管，按名字找到对应缓存
        │
        ▼
   AiminCache              ← 核心缓存单元，同时持有一级和二级
    ├── L1（Caffeine）      ← 第一层：本地内存，速度最快
    └── L2（L2Cache）       ← 第二层：Redis，多机共享
              │
              └── 写入/删除时 → Redis 广播 → AiminCacheListener
                                                    │
                                                    └── 通知其他服务器清本地缓存
```

---

## 五、每个文件的职责详解

---

### 1. `AiminCacheProperties.java`（本文件所在目录）

**职责：配置参数管理**

这个文件定义了整个缓存模块所有可配置的参数，并与 `application.yml` 绑定。
使用者只需要在配置文件中写 `aimin.cache.xxx = yyy` 就能调整缓存行为，不需要改代码。

**主要参数说明：**

- `dynamic`：是否允许动态创建缓存。开启后，`@Cacheable(value = "任意名称")` 会自动创建对应的缓存实例，不需要提前声明。
- `allowNullValues`：是否允许缓存空值。开启后，即使查询结果为 null 也会被缓存，可以防止**缓存穿透**（同一个不存在的 key 被反复查数据库）。
- `l1CacheSize`：本地内存最多存多少条数据，超出后自动淘汰最久未用的。
- `l1CacheExpire`：本地内存中的数据存活多少秒，到期自动失效。
- `l2CacheExpire`：Redis 中的数据存活多少秒，到期自动失效。
- `redisChannel`：Redis 发布订阅的频道名称，用于多服务器之间互相通知"有缓存更新了"。
- `cacheTimeUnit`：上面过期时间的单位，默认秒。

---

### 2. `AiminCache.java`

**职责：核心缓存单元，实现"先一级后二级"的读写逻辑**

这是整个模块最核心的类，它同时持有本地缓存（Caffeine）和 Redis 缓存（L2Cache），实现了以下逻辑：

**读取逻辑（lookup）：**
1. 先去本地内存找，找到直接返回（最快路径）。
2. 本地没有，去 Redis 找。
3. Redis 找到了，顺手回写到本地内存（下次更快）。
4. 两层都没有，返回 null，Spring 会去执行真实的业务方法查数据库，查完再调用写入逻辑。

**写入逻辑（put）：**
1. 写入 Redis。
2. 写入本地内存。
3. 向 Redis 频道发布一条广播消息，通知其他服务器："这个 key 的缓存更新了，你们清掉本地的旧数据"。

**key 的格式：** 存储时 key 会被拼接为 `缓存名:key值`，例如 `drugCache:1`，避免不同业务的缓存 key 在 Redis 里冲突。

**当前未完整实现的部分：**
- `evict()` 方法（对应 `@CacheEvict`）：删除指定 key 的缓存，当前为空实现，**调用后不会真正删除缓存**，这是一个待完善的 TODO。
- `clear()` 方法：清空整个缓存，同样为空实现。

---

### 3. `L2Cache.java`

**职责：封装所有 Redis 操作**

这个类是 Redis 的操作门面，`AiminCache` 不直接操作 Redis，而是通过它来调用。它做了三件事：

- **读取**：从 Redis 取值，并处理空值（Redis 不能存 Java 的 null，所以用字符串 `"null"` 代替，读取时再转回来）。
- **写入**：把数据写入 Redis，并自动附带过期时间。
- **广播**：把缓存变更消息发布到 Redis 频道，触发其他服务器的监听器。

---

### 4. `AiminCacheManager.java`

**职责：统一管理所有 AiminCache 实例**

Spring Cache 的工作方式是：有一个 `CacheManager`，当注解触发时，它根据 `value` 属性（如 `"drugCache"`）找到对应的 `Cache` 对象，再调用读写方法。

本类就是这个"管家"，它用一个 Map 存储所有 `AiminCache` 实例（key = 缓存名称）：

- 第一次用到某个缓存名时，自动创建 `AiminCache` 实例（包含独立的 Caffeine 实例），加入 Map。
- 后续再用同名缓存，直接从 Map 里取，不重复创建。
- 如果 `dynamic = false`，则不存在的缓存名直接返回 null（需要提前手动注册）。

---

### 5. `AiminCacheMessage.java`

**职责：定义广播消息的数据结构**

当某个服务器更新了缓存，需要通过 Redis 广播通知其他服务器。这个类就是那条"通知"的内容，包含三个字段：

- `cacheName`：哪个缓存被更新了（如 `drugCache`）。
- `key`：哪个具体的 key 变了（如 `1`，代表分类ID为1的缓存）。
- `pid`：发出通知的进程ID。用于让接收方判断"这条消息是不是自己发的"，如果是自己发的就不需要处理（自己已经更新过了）。

---

### 6. `AiminCacheListener.java`

**职责：监听 Redis 广播，清除本机过期的本地缓存**

这个类订阅了 Redis 的广播频道，一旦收到消息就执行以下逻辑：

1. 反序列化消息内容，得到 `AiminCacheMessage`。
2. 比对消息里的 `pid` 和自己当前进程的 `pid`。
3. 如果 `pid` 不同（说明是其他服务器发来的通知），就清掉本机对应 key 的本地缓存。
4. 如果 `pid` 相同（是自己发的），忽略，因为自己在 `put()` 的时候已经更新过本地缓存了。

**这就是多服务器数据一致性的保证机制。**

---

### 7. `AiminCacheAutoConfiguration.java`

**职责：模块的启动入口，把所有组件注册到 Spring 容器**

这个类是整个模块的"组装工厂"，它做三件事：

1. 创建 `L2Cache` Bean（Redis 操作对象）。
2. 创建 `AiminCacheManager` Bean（Spring Cache 会自动用它替代默认的 CacheManager）。
3. 创建 `RedisMessageListenerContainer` Bean（Redis 消息监听容器），把 `AiminCacheListener` 绑定到配置的 Redis 频道上，让广播监听生效。

---

### 8. `AutoConfiguration.imports`（resources/META-INF/spring/ 目录下）

**职责：让 Spring Boot 自动发现并加载本模块**

这个文件只有一行内容，就是 `AiminCacheAutoConfiguration` 的全类名。

Spring Boot 启动时会扫描所有 jar 包里的这个文件，发现了就自动执行里面列出的配置类。
没有这个文件，其他项目引入 `aimin-cache1` 这个依赖后，什么都不会生效。

---

## 六、完整的请求流程（以 @Cacheable 为例）

以查询分类ID=1的药品列表为例，`@Cacheable(value = "drugCache", key = "#categoryId")`：

```
第1次请求（缓存冷启动）：
用户请求 → @Cacheable 拦截 → AiminCacheManager.getCache("drugCache")
         → AiminCache.lookup(1)
         → 查本地内存 Caffeine：没有
         → 查 Redis（key = "drugCache:1"）：没有
         → 执行真实方法 findDrugByCategoryId(1) 查数据库
         → 查到结果 → AiminCache.put(1, 结果)
         → 写入 Redis "drugCache:1"
         → 写入本地内存 Caffeine
         → Redis 广播消息（其他服务器收到后清除自己的本地旧缓存）
         → 返回结果给用户

第2次请求（本地命中）：
用户请求 → @Cacheable 拦截 → AiminCache.lookup(1)
         → 查本地内存 Caffeine：命中！
         → 直接返回，不走任何网络请求
```

---

## 七、当前模块的已知不足和待完善点

| 问题 | 位置 | 影响 |
|---|---|---|
| `evict()` 为空实现 | `AiminCache.java` | `@CacheEvict` 注解无法真正删除缓存，调用 delete 接口后缓存不会被清除 |
| `clear()` 为空实现 | `AiminCache.java` | 无法清空整个缓存 |
| `get(key, Callable)` 返回 null | `AiminCache.java` | 在某些 Spring Cache 使用场景下可能出现问题 |
| L1 缓存回写不判空 | `AiminCache.lookup()` | Redis 未命中时也会将 null 写入 L1 缓存，存在轻微浪费 |
| 无缓存预热机制 | 整体 | 服务重启后 L1 缓存为空，第一批请求全部走 Redis |

---

## 八、如何在业务项目中使用本模块

### 第一步：引入依赖（pom.xml）

```xml
<dependency>
    <groupId>cn.zhage</groupId>
    <artifactId>aimin-cache1</artifactId>
    <version>0.0.1-SNAPSHOT</version>
</dependency>
```

### 第二步：启用缓存注解（启动类）

在 Spring Boot 启动类上加 `@EnableCaching`。

### 第三步：在 application.yml 中配置（可选，不配则用默认值）

```yaml
aimin:
  cache:
    l1-cache-size: 1000       # 本地内存最大条数
    l1-cache-expire: 120      # 本地缓存过期时间（秒）
    l2-cache-expire: 300      # Redis 缓存过期时间（秒）
    allow-null-values: true   # 是否缓存空值
    dynamic: true             # 是否动态创建缓存
    redis-channel: cache:invalidation  # 广播频道名
```

### 第四步：在业务代码中正常使用 Spring Cache 注解

- `@Cacheable`：查询时使用，结果自动写入两级缓存。
- `@CachePut`：更新时使用，强制刷新两级缓存。
- `@CacheEvict`：删除时使用（注意：当前 evict 逻辑未完整实现）。

业务代码无需感知缓存的内部实现，与使用原生 Spring Cache 完全一致。

---

## 九、总结

`aimin-cache1` 本质上是对 Spring Cache 抽象接口的一次自定义实现，用 Caffeine 做本地一级缓存，用 Redis 做共享二级缓存，并借助 Redis 发布订阅机制实现多实例间的缓存一致性。

它的最大价值在于：**对业务代码零侵入，只换底层实现，注解照常用**，同时获得了分布式环境下的高性能缓存能力。

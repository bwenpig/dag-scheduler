# DAG Scheduler SPI 设计文档

## 概述

DAG Scheduler 是一个 **SPI（Service Provider Interface）框架**，提供可扩展的节点执行器注册与管理能力。

### 模块边界

**重要：** dag-scheduler 不是完整的 DAG 引擎，它只提供执行器 SPI 层。

```
┌─────────────────────────────────────────────────────────────┐
│                    ai-workflow (业务层)                      │
│  ┌──────────────────────────────────────────────────────┐   │
│  │  • DAG 图解析与验证                                    │   │
│  │  • 拓扑排序与依赖管理                                  │   │
│  │  • 任务调度与并行执行                                  │   │
│  │  • 业务工作流实现                                      │   │
│  │  • 状态追踪与错误恢复                                  │   │
│  └──────────────────────────────────────────────────────┘   │
│                          ↓ 使用                              │
│  ┌──────────────────────────────────────────────────────┐   │
│  │           dag-scheduler (SPI 框架层)                   │   │
│  │  ┌────────────────────────────────────────────────┐   │   │
│  │  │  NodeExecutor 接口                              │   │   │
│  │  │  - getType() / getName() / getDescription()    │   │   │
│  │  │  - execute(context)                            │   │   │
│  │  │  - init() / destroy() / isAvailable()          │   │   │
│  │  └────────────────────────────────────────────────┘   │   │
│  │  ┌────────────────────────────────────────────────┐   │   │
│  │  │  ExecutorRegistry 注册中心                      │   │   │
│  │  │  - register() / unregister()                   │   │   │
│  │  │  - getExecutor() / getRegisteredTypes()        │   │   │
│  │  └────────────────────────────────────────────────┘   │   │
│  │  ┌────────────────────────────────────────────────┐   │   │
│  │  │  @NodeComponent 自动发现                        │   │   │
│  │  │  - Spring 启动时扫描注册                        │   │   │
│  │  │  - 支持多类型注册                               │   │   │
│  │  └────────────────────────────────────────────────┘   │   │
│  │  ┌────────────────────────────────────────────────┐   │   │
│  │  │  REST API 管理接口                              │   │   │
│  │  │  - GET /api/executors                          │   │   │
│  │  │  - POST /api/executors/{type}/disable          │   │   │
│  │  │  - DELETE /api/executors/{type}                │   │   │
│  │  └────────────────────────────────────────────────┘   │   │
│  └──────────────────────────────────────────────────────┘   │
└─────────────────────────────────────────────────────────────┘
```

### 职责划分

| 功能 | dag-scheduler (SPI 层) | ai-workflow (业务层) |
|------|------------------------|----------------------|
| NodeExecutor 接口 | ✅ 提供 | ❌ 使用 |
| 执行器注册中心 | ✅ 提供 | ❌ 使用 |
| 自动发现机制 | ✅ 提供 | ❌ 使用 |
| REST API 管理 | ✅ 提供 | ❌ 使用 |
| DAG 图解析 | ❌ 不提供 | ✅ 实现 |
| 拓扑排序 | ❌ 不提供 | ✅ 实现 |
| 任务调度 | ❌ 不提供 | ✅ 实现 |
| 依赖管理 | ❌ 不提供 | ✅ 实现 |
| 业务工作流 | ❌ 不提供 | ✅ 实现 |

---

## 核心组件

### 1. SPI 接口层 (`com.ben.dagscheduler.spi`)

#### NodeExecutor
```java
public interface NodeExecutor {
    String getType();
    String getName();
    String getDescription();
    NodeExecutionResult execute(NodeExecutionContext context) throws Exception;
    default void init() throws Exception { }
    default void destroy() throws Exception { }
    default boolean isAvailable() { return true; }
    default boolean validateInputs(NodeExecutionContext context) { return true; }
}
```

**职责：** 定义节点执行器的标准接口

#### NodeExecutionContext
执行上下文，封装：
- 节点元数据（ID、名称、类型）
- 输入参数
- 共享数据（线程安全）
- 超时配置

#### NodeExecutionResult
执行结果，包含：
- 执行状态（SUCCESS/FAILED/CANCELLED/TIMEOUT）
- 输出数据
- 错误信息
- 执行时间统计

#### ExecutionStatus
执行状态枚举：
- PENDING - 等待执行
- RUNNING - 正在执行
- SUCCESS - 执行成功
- FAILED - 执行失败
- CANCELLED - 已取消
- TIMEOUT - 超时

### 2. 注解层 (`com.ben.dagscheduler.annotation`)

#### @NodeComponent
```java
@NodeComponent(
    value = "python_script",           // 单类型（向后兼容）
    types = {"py", "python"},          // 多类型（新特性）
    name = "Python Script Executor",
    description = "执行 Python 脚本",
    enabled = true
)
public class PythonScriptExecutor implements NodeExecutor { ... }
```

**用途：** 标记自动发现的执行器组件

**属性：**
- `value` - 执行器类型标识（单类型，向后兼容）
- `types` - 执行器类型标识数组（支持多类型注册）
- `name` - 执行器名称
- `description` - 执行器描述
- `enabled` - 是否启用（默认 true）

**多类型注册：** 一个执行器可以注册到多个类型键下，适用于：
- 同一实现支持多种节点类型
- 类型别名场景
- 逐步迁移类型标识

#### @RemoteExecutor
```java
@RemoteExecutor(
    url = "http://remote-service/api", 
    timeout = 30000, 
    retries = 3,
    authToken = "secret-token"
)
public class RemoteExecutorImpl implements NodeExecutor { ... }
```

**用途：** 标记远程执行器（已废弃，推荐使用配置类）

**属性：**
- `url` - 远程服务 URL
- `timeout` - 超时时间（毫秒）
- `retries` - 重试次数
- `authToken` - 认证令牌

### 3. 配置层 (`com.ben.dagscheduler.config`)

#### DagExecutorProperties
```java
@Component
@ConfigurationProperties(prefix = "dag.executor")
public class DagExecutorProperties {
    private PythonProperties python = new PythonProperties();
    private RemoteProperties remote = new RemoteProperties();
    
    // Python 配置
    public static class PythonProperties {
        private String command = "python3";
        private long timeout = 60000;
    }
    
    // 远程执行器配置
    public static class RemoteProperties {
        private long timeout = 30000;
        private int maxRetries = 3;
        private String apiKey;
        private int connectionPoolSize = 10;
    }
}
```

**用途：** 集中管理所有执行器配置项

**配置项：**
```yaml
dag:
  executor:
    python:
      command: python3
      timeout: 60000
    remote:
      timeout: 30000
      max-retries: 3
      api-key: ${REMOTE_API_KEY:}
      connection-pool-size: 10
```

### 4. 注册中心 (`com.ben.dagscheduler.registry`)

#### ExecutorRegistry
执行器注册中心，提供：
- 注册/注销执行器
- 查询执行器
- 线程安全实现
- 支持一个执行器注册到多个类型键

#### ExecutorAutoDiscovery
自动发现机制：
- Spring 启动时扫描 `@NodeComponent` 注解
- 自动注册执行器
- 支持多类型注册
- 处理初始化异常

### 5. 服务层 (`com.ben.dagscheduler.service`)

#### ExecutorRegistrationService
运行时管理服务：
- 动态注册/注销执行器
- 启用/禁用执行器
- 执行节点任务

### 6. REST API (`com.ben.dagscheduler.controller`)

#### ExecutorController
管理接口：
- `GET /api/executors` - 获取所有执行器
- `GET /api/executors/{type}` - 获取特定执行器
- `POST /api/executors/{type}/disable` - 禁用执行器
- `POST /api/executors/{type}/enable` - 启用执行器
- `DELETE /api/executors/{type}` - 注销执行器
- `GET /api/executors/types` - 获取类型列表

### 7. 代理层 (`com.ben.dagscheduler.proxy`)

#### RemoteExecutorProxy
远程执行器代理：
- HTTP 客户端调用（Java 11+ HttpClient）
- 超时控制（可配置）
- 自动重试（指数退避）
- API Key 认证（Bearer + X-API-Key）
- 连接池支持
- 错误处理（超时/网络/HTTP 错误）

---

## 扩展指南

### 创建自定义执行器

1. 实现 `NodeExecutor` 接口
2. 添加 `@NodeComponent` 注解
3. 实现 `execute()` 方法
4. （可选）实现 `init()` 和 `destroy()` 管理资源

**示例：**
```java
@Component
@NodeComponent(
    value = "my_executor", 
    name = "My Custom Executor",
    description = "我的自定义执行器"
)
public class MyExecutor implements NodeExecutor {
    
    @Override
    public String getType() {
        return "my_executor";
    }
    
    @Override
    public NodeExecutionResult execute(NodeExecutionContext context) {
        // 获取输入
        String param = context.getInput("param", String.class);
        
        // 执行逻辑
        Map<String, Object> outputs = new HashMap<>();
        outputs.put("result", "processed: " + param);
        
        // 返回结果
        return NodeExecutionResult.success(
            context.getNodeId(),
            outputs,
            LocalDateTime.now(),
            LocalDateTime.now()
        );
    }
}
```

### 输入/输出数据

**输入参数：**
```java
Map<String, Object> inputs = context.getInputs();
String value = context.getInput("key", String.class);
Integer count = context.getInput("count", Integer.class);
```

**输出数据：**
```java
Map<String, Object> outputs = new HashMap<>();
outputs.put("outputKey", "outputValue");
outputs.put("resultData", complexObject);
return NodeExecutionResult.success(nodeId, outputs, startTime, endTime);
```

### 错误处理

```java
try {
    // 执行逻辑
} catch (Exception e) {
    return NodeExecutionResult.failed(
        context.getNodeId(),
        e.getMessage(),
        NodeExecutionResult.getStackTrace(e),
        startTime,
        LocalDateTime.now()
    );
}
```

### 超时处理

```java
if (context.hasTimeout()) {
    long timeoutMs = context.getTimeoutMs();
    // 实现超时逻辑
}
```

---

## 线程安全

- `ExecutorRegistry` 使用 `ConcurrentHashMap` 保证线程安全
- `NodeExecutionContext` 的共享数据使用 `ConcurrentHashMap`
- 执行器实现应保证线程安全或使用 `@Scope("prototype")`

---

## 生命周期

1. **启动阶段：**
   - Spring 扫描 `@NodeComponent` 注解
   - 调用 `init()` 方法
   - 注册到 `ExecutorRegistry`

2. **运行阶段：**
   - 通过 `ExecutorRegistrationService` 执行节点
   - 支持动态注册/注销
   - 支持启用/禁用

3. **关闭阶段：**
   - 调用 `destroy()` 方法
   - 清理资源

---

## 最佳实践

1. **保持执行器无状态** - 避免在执行器中保存状态
2. **快速失败** - 输入验证应在 `execute()` 开始时进行
3. **资源管理** - 在 `init()` 中获取资源，在 `destroy()` 中释放
4. **错误处理** - 捕获并记录所有异常，返回详细的错误信息
5. **日志记录** - 使用 SLF4J 记录关键执行步骤
6. **测试覆盖** - 为目标执行器编写单元测试，覆盖率>80%
7. **配置外部化** - 使用 `DagExecutorProperties` 管理配置项
8. **文档完善** - 编写 JavaDoc 和使用示例

---

## 测试

运行所有测试：
```bash
mvn test
```

查看覆盖率报告：
```bash
mvn jacoco:report
open target/site/jacoco/index.html
```

---

## 配置

在 `application.yml` 中配置：
```yaml
dag:
  executor:
    python:
      command: python3
      timeout: 60000
    remote:
      timeout: 30000
      max-retries: 3
      api-key: ${REMOTE_API_KEY:}
      connection-pool-size: 10
```

---

## 版本历史

- **0.1.0** - 初始版本
  - 核心 SPI 接口
  - 自动发现机制（支持多类型）
  - 运行时管理
  - REST API
  - 远程代理（超时/重试/认证/连接池）
  - 配置外部化
  - 示例执行器

---

## 模块依赖关系

```
ai-workflow (业务模块)
    ↓ 依赖
dag-scheduler (SPI 框架)
    ↓ 依赖
Spring Boot 3.2.3
    ↓ 依赖
Java 17
```

**注意：** dag-scheduler 不依赖 ai-workflow，保持 SPI 层的独立性和可复用性。

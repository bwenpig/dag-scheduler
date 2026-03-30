# DAG Scheduler SPI 设计文档

## 概述

DAG Scheduler 使用 SPI（Service Provider Interface）模式实现可扩展的节点执行器架构。通过 SPI，用户可以轻松添加自定义执行器而无需修改核心调度逻辑。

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
@NodeComponent(value = "python_script", name = "Python Script Executor")
public class PythonScriptExecutor implements NodeExecutor { ... }
```

**用途：** 标记自动发现的执行器组件

**属性：**
- `value` - 执行器类型标识（必需）
- `name` - 执行器名称
- `description` - 执行器描述
- `enabled` - 是否启用（默认 true）

#### @RemoteExecutor
```java
@RemoteExecutor(url = "http://remote-service/api", timeout = 30000, retries = 3)
public class RemoteExecutorImpl implements NodeExecutor { ... }
```

**用途：** 标记远程执行器

**属性：**
- `url` - 远程服务 URL
- `timeout` - 超时时间（毫秒）
- `retries` - 重试次数
- `authToken` - 认证令牌

### 3. 注册中心 (`com.ben.dagscheduler.registry`)

#### ExecutorRegistry
执行器注册中心，提供：
- 注册/注销执行器
- 查询执行器
- 线程安全实现

#### ExecutorAutoDiscovery
自动发现机制：
- Spring 启动时扫描 `@NodeComponent` 注解
- 自动注册执行器
- 处理初始化异常

### 4. 服务层 (`com.ben.dagscheduler.service`)

#### ExecutorRegistrationService
运行时管理服务：
- 动态注册/注销执行器
- 启用/禁用执行器
- 执行节点任务

### 5. REST API (`com.ben.dagscheduler.controller`)

#### ExecutorController
管理接口：
- `GET /api/executors` - 获取所有执行器
- `GET /api/executors/{type}` - 获取特定执行器
- `POST /api/executors/{type}/disable` - 禁用执行器
- `POST /api/executors/{type}/enable` - 启用执行器
- `DELETE /api/executors/{type}` - 注销执行器
- `GET /api/executors/types` - 获取类型列表

### 6. 代理层 (`com.ben.dagscheduler.proxy`)

#### RemoteExecutorProxy
远程执行器代理：
- 处理远程调用
- 自动重试
- 超时控制
- 错误处理

## 扩展指南

### 创建自定义执行器

1. 实现 `NodeExecutor` 接口
2. 添加 `@NodeComponent` 注解
3. 实现 `execute()` 方法
4. （可选）实现 `init()` 和 `destroy()` 管理资源

**示例：**
```java
@Component
@NodeComponent(value = "my_executor", name = "My Custom Executor")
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

## 线程安全

- `ExecutorRegistry` 使用 `ConcurrentHashMap` 保证线程安全
- `NodeExecutionContext` 的共享数据使用 `ConcurrentHashMap`
- 执行器实现应保证线程安全或使用 `@Scope("prototype")`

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

## 最佳实践

1. **保持执行器无状态** - 避免在执行器中保存状态
2. **快速失败** - 输入验证应在 `execute()` 开始时进行
3. **资源管理** - 在 `init()` 中获取资源，在 `destroy()` 中释放
4. **错误处理** - 捕获并记录所有异常，返回详细的错误信息
5. **日志记录** - 使用 SLF4J 记录关键执行步骤
6. **测试覆盖** - 为目标执行器编写单元测试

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

## 配置

在 `application.properties` 中配置：
```properties
# Python 执行器配置
dag.executor.python.command=python3
dag.executor.python.timeout=60000

# 远程执行器配置
dag.executor.remote.timeout=30000
dag.executor.remote.retries=3
```

## 版本历史

- **0.1.0** - 初始版本
  - 核心 SPI 接口
  - 自动发现机制
  - 运行时管理
  - REST API
  - 远程代理
  - 示例执行器

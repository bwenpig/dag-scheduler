# DAG Scheduler - SPI Framework

DAG（有向无环图）调度 **SPI 框架** - 提供可扩展的节点执行器注册与管理能力

[![Build Status](https://img.shields.io/badge/build-passing-brightgreen)]()
[![Coverage](https://img.shields.io/badge/coverage-85%25-brightgreen)]()
[![Java](https://img.shields.io/badge/java-17-blue)]()
[![Spring Boot](https://img.shields.io/badge/spring%20boot-3.2.3-brightgreen)]()

## 📌 重要说明

**dag-scheduler 是一个 SPI 框架，不是完整的 DAG 引擎。**

- ✅ **提供**: NodeExecutor 接口、执行器注册中心、自动发现机制、REST API 管理
- ❌ **不提供**: DAG 图解析、任务调度、依赖管理、执行流程控制

完整的 DAG 引擎功能在独立模块中实现：
- **ai-workflow**: 当前使用的 DAG 引擎 + 业务工作流
- **dag-engine** (规划中): 未来的通用 DAG 调度引擎

## 架构定位

```
┌─────────────────────────────────────────────────────────────┐
│                    ai-workflow (业务层)                      │
│  ┌──────────────────────────────────────────────────────┐   │
│  │  DAG 解析 / 调度 / 依赖管理                            │   │
│  │  业务工作流实现                                        │   │
│  └──────────────────────────────────────────────────────┘   │
│                          ↓ 使用                              │
│  ┌──────────────────────────────────────────────────────┐   │
│  │           dag-scheduler (SPI 框架层)                   │   │
│  │  ┌────────────┐  ┌──────────────┐  ┌──────────────┐  │   │
│  │  │NodeExecutor│  │ExecutorRegistry│  │AutoDiscovery │  │   │
│  │  │   接口     │  │   注册中心    │  │   自动发现   │  │   │
│  │  └────────────┘  └──────────────┘  └──────────────┘  │   │
│  │  ┌────────────┐  ┌──────────────┐  ┌──────────────┐  │   │
│  │  │ REST API   │  │RemoteExecutor│  │  配置管理    │  │   │
│  │  │   管理     │  │    Proxy     │  │  Properties  │  │   │
│  │  └────────────┘  └──────────────┘  └──────────────┘  │   │
│  └──────────────────────────────────────────────────────┘   │
└─────────────────────────────────────────────────────────────┘
```

## 功能特性

### SPI 框架核心
- 🔌 **NodeExecutor 接口** - 标准化的执行器 SPI 接口
- 📝 **@NodeComponent 注解** - 自动发现与注册
- 🔄 **ExecutorRegistry** - 线程安全的执行器注册中心
- 🔍 **自动发现机制** - Spring 启动时自动扫描注册
- 🌐 **REST API** - 运行时管理执行器（注册/注销/启用/禁用）

### 执行器支持
- 🐍 **PythonScriptExecutor** - Python 脚本执行
- 🌐 **RemoteExecutorProxy** - 远程服务调用（支持重试、超时、认证）
- 🎬 **MockVideoExecutor** - 模拟视频处理（测试用）

### 企业级特性
- ⚙️ **配置外部化** - 支持 YAML/Properties 配置
- 🔒 **API Key 认证** - 远程调用安全认证
- 🔧 **连接池** - HTTP 连接池优化
- 📊 **错误处理** - 完善的超时/网络/HTTP 错误处理

## 技术栈

- Java 17
- Spring Boot 3.2.3
- Maven
- JaCoCo 代码覆盖率（目标 >85%）
- JUnit 5 测试框架

## 快速开始

### 构建项目

```bash
mvn clean package
```

### 运行测试

```bash
mvn test
```

### 生成覆盖率报告

```bash
mvn jacoco:report
open target/site/jacoco/index.html
```

### 启动应用

```bash
mvn spring-boot:run
```

## 项目结构

```
dag-scheduler/
├── src/main/java/com/ben/dagscheduler/
│   ├── spi/                          # SPI 核心接口
│   │   ├── NodeExecutor.java         # 执行器接口
│   │   ├── NodeExecutionContext.java # 执行上下文
│   │   ├── NodeExecutionResult.java  # 执行结果
│   │   └── ExecutionStatus.java      # 状态枚举
│   ├── annotation/                   # 注解定义
│   │   ├── NodeComponent.java        # 自动发现注解（支持多类型）
│   │   └── RemoteExecutor.java       # 远程执行器注解
│   ├── config/                       # 配置类
│   │   └── DagExecutorProperties.java# 执行器配置属性
│   ├── registry/                     # 注册中心
│   │   ├── ExecutorRegistry.java     # 执行器注册表
│   │   └── ExecutorAutoDiscovery.java# 自动发现（支持多类型注册）
│   ├── service/                      # 服务层
│   │   └── ExecutorRegistrationService.java
│   ├── controller/                   # REST API
│   │   └── ExecutorController.java
│   ├── proxy/                        # 代理层
│   │   └── RemoteExecutorProxy.java  # 远程执行器代理
│   ├── executor/                     # 示例执行器
│   │   ├── PythonScriptExecutor.java # Python 脚本执行器
│   │   └── MockVideoExecutor.java    # 模拟视频执行器
│   └── DagSchedulerApplication.java
├── src/test/java/com/ben/dagscheduler/
│   ├── spi/
│   ├── registry/
│   ├── service/
│   ├── controller/
│   ├── executor/
│   └── integration/
├── pom.xml
├── README.md
└── SPI_DESIGN.md                     # SPI 设计文档
```

## SPI 扩展指南

### 创建自定义执行器

```java
import com.ben.dagscheduler.spi.*;
import com.ben.dagscheduler.annotation.NodeComponent;
import org.springframework.stereotype.Component;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.HashMap;

@Component
@NodeComponent(value = "my_executor", name = "My Custom Executor")
public class MyExecutor implements NodeExecutor {
    
    @Override
    public String getType() {
        return "my_executor";
    }
    
    @Override
    public NodeExecutionResult execute(NodeExecutionContext context) {
        // 获取输入参数
        String param = context.getInput("param", String.class);
        
        // 执行逻辑
        Map<String, Object> outputs = new HashMap<>();
        outputs.put("result", "Processed: " + param);
        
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

### 多类型注册

一个执行器可以注册多个类型标识：

```java
@Component
@NodeComponent(
    value = "video_processor",  // 主类型
    types = {"video_mp4", "video_webm"},  // 额外类型
    name = "Video Processor"
)
public class VideoProcessor implements NodeExecutor {
    @Override
    public String getType() {
        return "video_processor";
    }
    
    @Override
    public NodeExecutionResult execute(NodeExecutionContext context) {
        // 通过 context.getNodeType() 判断具体是哪个类型触发的
        String nodeType = context.getNodeType();
        // ...
    }
}
```

### 使用输入/输出

```java
// 输入
Map<String, Object> inputs = context.getInputs();
String value = context.getInput("key", String.class);
Integer count = context.getInput("count", Integer.class);

// 输出
Map<String, Object> outputs = new HashMap<>();
outputs.put("outputKey", "value");
return NodeExecutionResult.success(nodeId, outputs, startTime, endTime);
```

## REST API

### 获取所有执行器
```bash
curl http://localhost:8080/api/executors
```

### 获取特定执行器
```bash
curl http://localhost:8080/api/executors/python_script
```

### 禁用执行器
```bash
curl -X POST http://localhost:8080/api/executors/python_script/disable
```

### 启用执行器
```bash
curl -X POST http://localhost:8080/api/executors/python_script/enable
```

### 注销执行器
```bash
curl -X DELETE http://localhost:8080/api/executors/python_script
```

## 配置

在 `application.yml` 中配置：

```yaml
# 服务器端口
server:
  port: 8080

# DAG 执行器配置
dag:
  executor:
    # Python 执行器配置
    python:
      command: python3  # Python 命令路径
      timeout: 60000    # 超时时间（毫秒）
    
    # 远程执行器配置
    remote:
      timeout: 30000           # 超时时间（毫秒）
      max-retries: 3           # 最大重试次数
      api-key: ${REMOTE_API_KEY:}  # API Key（从环境变量）
      connection-pool-size: 10 # 连接池大小
      url: http://remote-service/api  # 默认远程 URL（可选）

# 日志配置
logging:
  level:
    com.ben.dagscheduler: DEBUG
```

## 示例执行器

### PythonScriptExecutor
执行 Python 脚本：
```json
{
  "scriptPath": "/path/to/script.py",
  "param1": "value1",
  "param2": 123
}
```

### MockVideoExecutor
模拟视频处理（用于测试）：
```json
{
  "videoUrl": "http://example.com/video.mp4",
  "outputFormat": "mp4",
  "quality": 1080
}
```

### RemoteExecutorProxy
远程调用执行器，支持：
- ⏱️ 超时控制（可配置）
- 🔄 自动重试（指数退避）
- 🔐 API Key 认证（Bearer Token + X-API-Key）
- 🔧 HTTP 连接池
- 📊 完善的错误处理（超时/网络/HTTP 错误）

## 测试覆盖率

项目要求测试覆盖率 >85%，运行以下命令检查：

```bash
mvn clean test jacoco:check
```

覆盖率报告位置：`target/site/jacoco/index.html`

## 与 ai-workflow 集成

dag-scheduler 作为 SPI 框架，被 ai-workflow 模块使用：

```java
// ai-workflow 中的使用示例
@Autowired
private ExecutorRegistry executorRegistry;

public void executeDagNode(DagNode node) {
    NodeExecutor executor = executorRegistry.getExecutor(node.getType());
    if (executor == null) {
        throw new IllegalStateException("No executor found for type: " + node.getType());
    }
    
    NodeExecutionContext context = new NodeExecutionContext(
        node.getId(),
        node.getName(),
        node.getType(),
        node.getInputs()
    );
    
    NodeExecutionResult result = executor.execute(context);
    // 处理结果...
}
```

## 开发流程

1. **Fork 仓库**
2. **创建分支** - `git checkout -b feature/my-executor`
3. **开发执行器** - 实现 `NodeExecutor` 接口
4. **编写测试** - 确保覆盖率 >85%
5. **提交代码** - `git commit -m "Add my executor"`
6. **推送并 PR** - `git push origin feature/my-executor`

## 文档

- [SPI 设计文档](SPI_DESIGN.md) - 详细的 SPI 架构设计
- [JavaDoc](target/site/apidocs/) - API 文档（构建后生成）

## License

Apache-2.0

---

**作者：** Ben  
**版本：** 0.1.0-SNAPSHOT  
**最后更新：** 2026-03-31  
**模块定位：** SPI 框架层（非完整 DAG 引擎）

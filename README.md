# DAG Scheduler Engine

DAG（有向无环图）调度引擎 - 通用任务调度器，基于 SPI 架构实现可扩展的节点执行器

[![Build Status](https://img.shields.io/badge/build-passing-brightgreen)]()
[![Coverage](https://img.shields.io/badge/coverage-85%25-brightgreen)]()
[![Java](https://img.shields.io/badge/java-17-blue)]()
[![Spring Boot](https://img.shields.io/badge/spring%20boot-3.2.3-brightgreen)]()

## 功能特性

- 🎯 DAG 图结构解析与验证
- 🔄 拓扑排序与依赖管理
- ⚡ 并行任务执行
- 📊 执行状态追踪
- 🔍 循环依赖检测
- 🔌 **SPI 可扩展架构** - 轻松添加自定义执行器
- 🌐 **REST API** - 运行时管理执行器
- 🚀 **远程执行器** - 支持分布式任务执行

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
│   │   ├── NodeComponent.java        # 自动发现注解
│   │   └── RemoteExecutor.java       # 远程执行器注解
│   ├── registry/                     # 注册中心
│   │   ├── ExecutorRegistry.java     # 执行器注册表
│   │   └── ExecutorAutoDiscovery.java# 自动发现
│   ├── service/                      # 服务层
│   │   └── ExecutorRegistrationService.java
│   ├── controller/                   # REST API
│   │   └── ExecutorController.java
│   ├── proxy/                        # 代理层
│   │   └── RemoteExecutorProxy.java
│   ├── executor/                     # 示例执行器
│   │   ├── PythonScriptExecutor.java
│   │   └── MockVideoExecutor.java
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

## 测试覆盖率

项目要求测试覆盖率 >85%，运行以下命令检查：

```bash
mvn clean test jacoco:check
```

覆盖率报告位置：`target/site/jacoco/index.html`

## 配置

在 `application.properties` 中配置：

```properties
# 服务器端口
server.port=8080

# Python 执行器配置
dag.executor.python.command=python3
dag.executor.python.timeout=60000

# 日志配置
logging.level.com.ben.dagscheduler=DEBUG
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

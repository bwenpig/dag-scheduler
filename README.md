# DAG Scheduler Engine

DAG（有向无环图）调度引擎 - 通用任务调度器

## 功能特性

- 🎯 DAG 图结构解析与验证
- 🔄 拓扑排序与依赖管理
- ⚡ 并行任务执行
- 📊 执行状态追踪
- 🔍 循环依赖检测

## 技术栈

- Java 17
- Spring Boot 3.2.3
- Maven
- JaCoCo 代码覆盖率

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
```

## 项目结构

```
dag-scheduler/
├── src/
│   ├── main/
│   │   └── java/com/ben/dagscheduler/
│   └── test/
│       └── java/com/ben/dagscheduler/
├── pom.xml
└── README.md
```

## License

Apache-2.0

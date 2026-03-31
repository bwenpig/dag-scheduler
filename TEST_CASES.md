# DAG Scheduler 测试用例设计

> 根据 Code Review 修复点设计，覆盖远程执行器、配置外部化、多类型注解三大模块

---

## 一、远程执行器测试 (RemoteExecutorProxy)

### 1.1 超时测试

| 用例 ID | 测试场景 | 测试步骤 | 预期结果 |
|--------|---------|---------|---------|
| RE-TIMEOUT-001 | 模拟慢响应超时 | 1. 配置 timeout=100ms<br>2. Mock HTTP 响应延迟 500ms<br>3. 执行远程调用 | 1. 抛出 HttpTimeoutException<br>2. 返回失败结果<br>3. 错误信息包含"timeout" |
| RE-TIMEOUT-002 | 超时后重试 | 1. 配置 timeout=100ms, retries=2<br>2. Mock 前 2 次延迟超时，第 3 次正常<br>3. 执行调用 | 1. 重试 2 次<br>2. 第 3 次成功<br>3. 总耗时>200ms |
| RE-TIMEOUT-003 | 连续超时达到最大重试 | 1. 配置 timeout=100ms, retries=3<br>2. Mock 所有请求超时<br>3. 执行调用 | 1. 重试 3 次后失败<br>2. 错误信息包含"after 4 attempts" |

### 1.2 重试测试

| 用例 ID | 测试场景 | 测试步骤 | 预期结果 |
|--------|---------|---------|---------|
| RE-RETRY-001 | 网络错误后重试成功 | 1. 配置 retries=3<br>2. Mock 第 1 次 IOException<br>3. Mock 第 2 次成功<br>4. 执行调用 | 1. 第 1 次失败后重试<br>2. 第 2 次成功返回<br>3. 不继续重试 |
| RE-RETRY-002 | 5xx 错误重试 | 1. 配置 retries=3<br>2. Mock HTTP 503<br>3. Mock HTTP 200<br>4. 执行调用 | 1. 503 后重试<br>2. 200 成功<br>3. 记录重试日志 |
| RE-RETRY-003 | 4xx 错误不重试 | 1. 配置 retries=3<br>2. Mock HTTP 401<br>3. 执行调用 | 1. 立即返回失败<br>2. 不重试<br>3. 错误信息包含"401" |
| RE-RETRY-004 | 指数退避延迟 | 1. 配置 retries=3<br>2. Mock 连续失败<br>3. 记录每次重试时间 | 1. 第 1 次重试延迟~1s<br>2. 第 2 次延迟~2s<br>3. 第 3 次延迟~3s |

### 1.3 认证测试

| 用例 ID | 测试场景 | 测试步骤 | 预期结果 |
|--------|---------|---------|---------|
| RE-AUTH-001 | API Key 验证 - 有密钥 | 1. 配置 apiKey="test-key"<br>2. Mock HTTP 请求<br>3. 验证请求头 | 1. Authorization: Bearer test-key<br>2. X-API-Key: test-key |
| RE-AUTH-002 | API Key 验证 - 无密钥 | 1. 不配置 apiKey<br>2. Mock HTTP 请求<br>3. 验证请求头 | 1. 无 Authorization 头<br>2. 无 X-API-Key 头 |
| RE-AUTH-003 | 认证失败处理 | 1. 配置错误 apiKey<br>2. Mock HTTP 401<br>3. 执行调用 | 1. 返回 401 失败<br>2. 不重试<br>3. 错误信息清晰 |
| RE-AUTH-004 | 从注解读取认证 | 1. 使用@RemoteExecutor(authToken="anno-token")<br>2. 初始化代理<br>3. 验证 apiKey | apiKey="anno-token" |

### 1.4 网络错误测试

| 用例 ID | 测试场景 | 测试步骤 | 预期结果 |
|--------|---------|---------|---------|
| RE-NET-001 | 连接失败 | 1. 配置无效 URL<br>2. 执行调用 | 1. 抛出 IOException<br>2. 返回失败结果<br>3. 错误信息包含"Connection refused" |
| RE-NET-002 | DNS 解析失败 | 1. 配置不存在的域名<br>2. 执行调用 | 1. 抛出 UnknownHostException<br>2. 返回失败结果 |
| RE-NET-003 | 服务不可用 | 1. 配置正确 URL 但服务未启动<br>2. 执行调用 | 1. 连接失败<br>2. 错误信息清晰 |

### 1.5 HTTP 错误测试

| 用例 ID | 测试场景 | 测试步骤 | 预期结果 |
|--------|---------|---------|---------|
| RE-HTTP-001 | HTTP 200 成功 | 1. Mock HTTP 200<br>2. 执行调用 | 1. 返回成功结果<br>2. outputs 包含响应数据 |
| RE-HTTP-002 | HTTP 201 创建成功 | 1. Mock HTTP 201<br>2. 执行调用 | 1. 返回成功结果<br>2. httpStatus=201 |
| RE-HTTP-003 | HTTP 400 请求错误 | 1. Mock HTTP 400<br>2. 执行调用 | 1. 返回失败<br>2. 不重试<br>3. 错误信息包含"400" |
| RE-HTTP-004 | HTTP 401 未授权 | 1. Mock HTTP 401<br>2. 执行调用 | 1. 返回失败<br>2. 不重试 |
| RE-HTTP-005 | HTTP 403 禁止访问 | 1. Mock HTTP 403<br>2. 执行调用 | 1. 返回失败<br>2. 不重试 |
| RE-HTTP-006 | HTTP 404 未找到 | 1. Mock HTTP 404<br>2. 执行调用 | 1. 返回失败<br>2. 不重试 |
| RE-HTTP-007 | HTTP 500 服务器错误 | 1. Mock HTTP 500<br>2. 执行调用 | 1. 返回失败<br>2. 重试 3 次 |
| RE-HTTP-008 | HTTP 502 网关错误 | 1. Mock HTTP 502<br>2. 执行调用 | 1. 返回失败<br>2. 重试 3 次 |
| RE-HTTP-009 | HTTP 503 服务不可用 | 1. Mock HTTP 503<br>2. 执行调用 | 1. 返回失败<br>2. 重试 3 次 |
| RE-HTTP-010 | HTTP 504 网关超时 | 1. Mock HTTP 504<br>2. 执行调用 | 1. 返回失败<br>2. 重试 3 次 |

---

## 二、配置外部化测试 (DagExecutorProperties)

### 2.1 默认值测试

| 用例 ID | 测试场景 | 测试步骤 | 预期结果 |
|--------|---------|---------|---------|
| CFG-DEF-001 | 远程超时默认值 | 1. 不配置 dag.executor.remote.timeout<br>2. 读取配置 | timeout=30000 |
| CFG-DEF-002 | 远程重试默认值 | 1. 不配置 dag.executor.remote.max-retries<br>2. 读取配置 | maxRetries=3 |
| CFG-DEF-003 | 连接池默认值 | 1. 不配置 dag.executor.remote.connection-pool-size<br>2. 读取配置 | connectionPoolSize=10 |
| CFG-DEF-004 | Python 命令默认值 | 1. 不配置 dag.executor.python.command<br>2. 读取配置 | command="python3" |
| CFG-DEF-005 | Python 超时默认值 | 1. 不配置 dag.executor.python.timeout<br>2. 读取配置 | timeout=60000 |

### 2.2 自定义值测试

| 用例 ID | 测试场景 | 测试步骤 | 预期结果 |
|--------|---------|---------|---------|
| CFG-CUSTOM-001 | 自定义远程超时 | 1. 配置 dag.executor.remote.timeout=60000<br>2. 读取配置 | timeout=60000 |
| CFG-CUSTOM-002 | 自定义重试次数 | 1. 配置 dag.executor.remote.max-retries=5<br>2. 读取配置 | maxRetries=5 |
| CFG-CUSTOM-003 | 自定义 API Key | 1. 配置 dag.executor.remote.api-key=custom-key<br>2. 读取配置 | apiKey="custom-key" |
| CFG-CUSTOM-004 | 配置覆盖默认值 | 1. 配置所有远程参数<br>2. 验证所有值 | 所有配置值与配置一致 |

### 2.3 环境变量测试

| 用例 ID | 测试场景 | 测试步骤 | 预期结果 |
|--------|---------|---------|---------|
| CFG-ENV-001 | 环境变量设置超时 | 1. 设置 DAG_EXECUTOR_REMOTE_TIMEOUT=45000<br>2. 启动应用<br>3. 读取配置 | timeout=45000 |
| CFG-ENV-002 | 环境变量设置 API Key | 1. 设置 DAG_EXECUTOR_REMOTE_APIKEY=env-key<br>2. 启动应用<br>3. 读取配置 | apiKey="env-key" |
| CFG-ENV-003 | 配置文件优先于环境变量 | 1. 同时设置环境变量和配置文件<br>2. 验证配置值 | 配置文件值优先 |

---

## 三、多类型注解测试 (NodeComponent)

### 3.1 单类型注册

| 用例 ID | 测试场景 | 测试步骤 | 预期结果 |
|--------|---------|---------|---------|
| ANNO-SINGLE-001 | 使用 value() 注册单类型 | 1. @NodeComponent("video")<br>2. 启动扫描<br>3. 查询注册表 | 1. 执行器注册成功<br>2. getType()="video" |
| ANNO-SINGLE-002 | 单类型向后兼容 | 1. 使用旧版@NodeComponent(value="python")<br>2. 验证兼容性 | 1. 正常注册<br>2. 无警告日志 |

### 3.2 多类型注册

| 用例 ID | 测试场景 | 测试步骤 | 预期结果 |
|--------|---------|---------|---------|
| ANNO-MULTI-001 | 使用 types() 注册多类型 | 1. @NodeComponent(types={"video","image"})<br>2. 启动扫描<br>3. 查询注册表 | 1. 执行器注册 2 个类型<br>2. 可通过任一类型查找 |
| ANNO-MULTI-002 | 多类型共享实例 | 1. 注册多类型执行器<br>2. 通过 type1 获取<br>3. 通过 type2 获取 | 1. 返回同一实例<br>2. hashCode 相同 |
| ANNO-MULTI-003 | 多类型与 value() 共存 | 1. @NodeComponent(value="main", types={"alias1","alias2"})<br>2. 验证注册 | 1. 主类型="main"<br>2. 别名类型="alias1","alias2" |

### 3.3 向后兼容测试

| 用例 ID | 测试场景 | 测试步骤 | 预期结果 |
|--------|---------|---------|---------|
| ANNO-COMPAT-001 | 旧版单类型注解 | 1. 使用@NodeComponent("old-type")<br>2. 启动应用 | 1. 正常加载<br>2. 无异常 |
| ANNO-COMPAT-002 | 新版多类型注解 | 1. 使用@NodeComponent(types={"new-type"})<br>2. 启动应用 | 1. 正常加载<br>2. 无异常 |
| ANNO-COMPAT-003 | 混合使用 | 1. 部分执行器用 value()<br>2. 部分用 types()<br>3. 启动应用 | 1. 所有执行器正常注册<br>2. 无冲突 |
| ANNO-COMPAT-004 | enabled=false 禁用 | 1. @NodeComponent(value="test", enabled=false)<br>2. 启动扫描 | 1. 执行器不注册<br>2. 注册表无此类型 |

---

## 四、集成测试

### 4.1 端到端流程

| 用例 ID | 测试场景 | 测试步骤 | 预期结果 |
|--------|---------|---------|---------|
| INT-E2E-001 | 完整 DAG 执行 | 1. 创建包含远程节点的 DAG<br>2. 提交执行<br>3. 等待完成 | 1. DAG 状态=COMPLETED<br>2. 所有节点执行成功 |
| INT-E2E-002 | 远程节点失败处理 | 1. 创建 DAG，远程节点 Mock 失败<br>2. 提交执行 | 1. DAG 状态=FAILED<br>2. 错误信息传递正确 |
| INT-E2E-003 | 混合执行器 DAG | 1. 创建包含 Python+ 远程节点的 DAG<br>2. 提交执行 | 1. 所有节点按类型路由<br>2. 执行成功 |

---

## 五、性能测试（可选）

### 5.1 并发注册

| 用例 ID | 测试场景 | 测试步骤 | 预期结果 |
|--------|---------|---------|---------|
| PERF-REG-001 | 100 个执行器并发注册 | 1. 并发创建 100 个执行器<br>2. 同时注册<br>3. 验证注册表 | 1. 所有注册成功<br>2. 无死锁<br>3. 耗时<5s |

### 5.2 远程调用延迟

| 用例 ID | 测试场景 | 测试步骤 | 预期结果 |
|--------|---------|---------|---------|
| PERF-LAT-001 | 单次远程调用延迟 | 1. Mock 远程服务延迟 50ms<br>2. 执行 100 次调用<br>3. 统计平均延迟 | 1. 平均延迟<100ms<br>2. P99<200ms |
| PERF-LAT-002 | 并发远程调用 | 1. 并发执行 10 个远程调用<br>2. 统计总耗时 | 1. 总耗时<单次×10<br>2. 证明并发执行 |

### 5.3 内存使用

| 用例 ID | 测试场景 | 测试步骤 | 预期结果 |
|--------|---------|---------|---------|
| PERF-MEM-001 | 执行器注册内存 | 1. 注册 100 个执行器<br>2. 测量堆内存 | 1. 内存增长<50MB<br>2. 无内存泄漏 |

---

## 测试执行优先级

### P0 - 必须通过（阻塞发布）
- RE-TIMEOUT-001, RE-TIMEOUT-003
- RE-RETRY-001, RE-RETRY-003
- RE-AUTH-001, RE-AUTH-003
- RE-HTTP-001, RE-HTTP-003, RE-HTTP-007
- CFG-DEF-001, CFG-DEF-002
- ANNO-SINGLE-001, ANNO-MULTI-001

### P1 - 重要（建议通过）
- RE-TIMEOUT-002
- RE-RETRY-002, RE-RETRY-004
- RE-AUTH-002, RE-AUTH-004
- RE-NET-001, RE-NET-002
- RE-HTTP-004 ~ RE-HTTP-010
- CFG-CUSTOM-001 ~ CFG-CUSTOM-004
- ANNO-SINGLE-002, ANNO-MULTI-002, ANNO-MULTI-003

### P2 - 可选（增强覆盖）
- CFG-ENV-001 ~ CFG-ENV-003
- ANNO-COMPAT-001 ~ ANNO-COMPAT-004
- INT-E2E-001 ~ INT-E2E-003
- PERF-* 所有性能测试

---

## 测试数据准备

### Mock 服务
```yaml
mock_server:
  port: 8888
  endpoints:
    - path: /success
      method: POST
      status: 200
      delay: 0ms
      response: {"status": "success"}
    
    - path: /slow
      method: POST
      status: 200
      delay: 500ms
      response: {"status": "success"}
    
    - path: /timeout
      method: POST
      status: 200
      delay: 5000ms
      response: {"status": "success"}
    
    - path: /error-401
      method: POST
      status: 401
      response: {"error": "Unauthorized"}
    
    - path: /error-500
      method: POST
      status: 500
      response: {"error": "Internal Server Error"}
```

### 测试配置文件
```yaml
# application-test.yml
dag:
  executor:
    remote:
      url: http://localhost:8888/success
      timeout: 100
      max-retries: 3
      api-key: test-key
      connection-pool-size: 5
    python:
      command: python3
      timeout: 30000
```

---

*文档版本：1.0*
*创建日期：2026-03-31*
*作者：龙波儿*

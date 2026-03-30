package com.ben.dagscheduler.executor;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.HashMap;
import java.util.concurrent.TimeUnit;

import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.ben.dagscheduler.spi.NodeExecutor;
import com.ben.dagscheduler.spi.NodeExecutionContext;
import com.ben.dagscheduler.spi.NodeExecutionResult;
import com.ben.dagscheduler.annotation.NodeComponent;
import com.ben.dagscheduler.config.DagExecutorProperties;

/**
 * Python 脚本执行器
 * 
 * 执行 Python 脚本并返回结果
 * 
 * @author Ben
 * @since 0.1.0
 */
@Component
@NodeComponent(value = "python_script", name = "Python Script Executor", description = "执行 Python 脚本")
public class PythonScriptExecutor implements NodeExecutor {
    
    private static final Logger logger = LoggerFactory.getLogger(PythonScriptExecutor.class);
    
    /**
     * 配置属性
     */
    private final DagExecutorProperties properties;
    
    /**
     * Python 命令路径
     */
    @Value("${dag.executor.python.command:python3}")
    private String pythonCommand;
    
    /**
     * 脚本超时时间（毫秒）
     */
    @Value("${dag.executor.python.timeout:60000}")
    private long scriptTimeoutMs;
    
    /**
     * 默认构造器
     */
    public PythonScriptExecutor() {
        this.properties = null;
    }
    
    /**
     * 带配置的构造器
     * 
     * @param properties 配置属性
     */
    @Autowired
    public PythonScriptExecutor(DagExecutorProperties properties) {
        this.properties = properties;
        this.pythonCommand = properties.getPython().getCommand();
        this.scriptTimeoutMs = properties.getPython().getTimeout();
    }
    
    @Override
    public String getType() {
        return "python_script";
    }
    
    @Override
    public String getName() {
        return "Python Script Executor";
    }
    
    @Override
    public String getDescription() {
        return "Executes Python scripts with provided inputs";
    }
    
    @Override
    public NodeExecutionResult execute(NodeExecutionContext context) {
        LocalDateTime startTime = LocalDateTime.now();
        
        try {
            // 获取脚本路径
            String scriptPath = context.getInput("scriptPath", String.class);
            if (scriptPath == null || scriptPath.isEmpty()) {
                return NodeExecutionResult.failed(
                    context.getNodeId(),
                    "scriptPath parameter is required",
                    null,
                    startTime,
                    LocalDateTime.now()
                );
            }
            
            // 验证脚本存在
            Path script = Paths.get(scriptPath);
            if (!Files.exists(script)) {
                return NodeExecutionResult.failed(
                    context.getNodeId(),
                    "Script not found: " + scriptPath,
                    null,
                    startTime,
                    LocalDateTime.now()
                );
            }
            
            // 构建命令
            ProcessBuilder processBuilder = new ProcessBuilder(
                pythonCommand, scriptPath
            );
            
            // 添加输入参数作为环境变量
            Map<String, Object> inputs = context.getInputs();
            for (Map.Entry<String, Object> entry : inputs.entrySet()) {
                if (!"scriptPath".equals(entry.getKey())) {
                    String value = entry.getValue() != null ? entry.getValue().toString() : "";
                    processBuilder.environment().put("INPUT_" + entry.getKey().toUpperCase(), value);
                }
            }
            
            // 设置工作目录
            processBuilder.directory(script.getParent().toFile());
            
            // 执行脚本
            Process process = processBuilder.start();
            
            // 等待完成
            boolean completed = process.waitFor(scriptTimeoutMs, TimeUnit.MILLISECONDS);
            
            if (!completed) {
                process.destroyForcibly();
                return NodeExecutionResult.failed(
                    context.getNodeId(),
                    "Script execution timeout after " + scriptTimeoutMs + "ms",
                    null,
                    startTime,
                    LocalDateTime.now()
                );
            }
            
            // 读取输出
            String stdout = readStream(process.getInputStream());
            String stderr = readStream(process.getErrorStream());
            int exitCode = process.exitValue();
            
            LocalDateTime endTime = LocalDateTime.now();
            
            if (exitCode == 0) {
                Map<String, Object> outputs = new HashMap<>();
                outputs.put("stdout", stdout);
                outputs.put("stderr", stderr);
                outputs.put("exitCode", exitCode);
                
                logger.info("Python script executed successfully: {}", scriptPath);
                return NodeExecutionResult.success(context.getNodeId(), outputs, startTime, endTime);
            } else {
                return NodeExecutionResult.failed(
                    context.getNodeId(),
                    "Script exited with code " + exitCode + ": " + stderr,
                    null,
                    startTime,
                    endTime
                );
            }
            
        } catch (Exception e) {
            logger.error("Python script execution failed", e);
            return NodeExecutionResult.failed(
                context.getNodeId(),
                e.getMessage(),
                NodeExecutionResult.getStackTrace(e),
                startTime,
                LocalDateTime.now()
            );
        }
    }
    
    /**
     * 读取输入流
     */
    private String readStream(java.io.InputStream inputStream) throws IOException {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream))) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append("\n");
            }
        }
        return sb.toString().trim();
    }
    
    /**
     * 设置 Python 命令
     */
    public void setPythonCommand(String pythonCommand) {
        this.pythonCommand = pythonCommand;
    }
    
    /**
     * 设置脚本超时时间
     */
    public void setScriptTimeoutMs(long scriptTimeoutMs) {
        this.scriptTimeoutMs = scriptTimeoutMs;
    }
    
    /**
     * 获取 Python 命令
     */
    public String getPythonCommand() {
        return pythonCommand;
    }
    
    /**
     * 获取脚本超时时间
     */
    public long getScriptTimeoutMs() {
        return scriptTimeoutMs;
    }
    
    @Override
    public boolean validateInputs(NodeExecutionContext context) {
        String scriptPath = context.getInput("scriptPath", String.class);
        return scriptPath != null && !scriptPath.isEmpty();
    }
}

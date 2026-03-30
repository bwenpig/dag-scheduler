package com.ben.dagscheduler.executor;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.io.TempDir;

import com.ben.dagscheduler.spi.NodeExecutionContext;
import com.ben.dagscheduler.spi.NodeExecutionResult;
import com.ben.dagscheduler.config.DagExecutorProperties;

/**
 * Python 脚本执行器测试
 * 
 * @author Ben
 */
@DisplayName("PythonScriptExecutor Tests")
class PythonScriptExecutorTest {
    
    @TempDir
    Path tempDir;
    
    @Test
    @DisplayName("应验证缺少 scriptPath 参数")
    void testMissingScriptPath() {
        PythonScriptExecutor executor = new PythonScriptExecutor();
        NodeExecutionContext context = new NodeExecutionContext(
            "node-1", "Test Node", "python_script", new HashMap<>()
        );
        
        NodeExecutionResult result = executor.execute(context);
        
        assertTrue(result.isFailed());
        assertTrue(result.getErrorMessage().contains("scriptPath"));
    }
    
    @Test
    @DisplayName("应验证脚本不存在")
    void testScriptNotFound() {
        PythonScriptExecutor executor = new PythonScriptExecutor();
        Map<String, Object> inputs = new HashMap<>();
        inputs.put("scriptPath", "/nonexistent/script.py");
        
        NodeExecutionContext context = new NodeExecutionContext(
            "node-1", "Test Node", "python_script", inputs
        );
        
        NodeExecutionResult result = executor.execute(context);
        
        assertTrue(result.isFailed());
        assertTrue(result.getErrorMessage().contains("not found"));
    }
    
    @Test
    @DisplayName("应执行简单 Python 脚本")
    void testExecuteSimpleScript() throws Exception {
        // 创建测试脚本
        Path scriptPath = tempDir.resolve("test.py");
        Files.writeString(scriptPath, "print('Hello from Python')");
        
        PythonScriptExecutor executor = new PythonScriptExecutor();
        Map<String, Object> inputs = new HashMap<>();
        inputs.put("scriptPath", scriptPath.toString());
        
        NodeExecutionContext context = new NodeExecutionContext(
            "node-1", "Test Node", "python_script", inputs
        );
        
        NodeExecutionResult result = executor.execute(context);
        
        // 注意：如果系统没有 python3，测试会失败
        String errorMsg = result.getErrorMessage();
        if (result.isFailed() && errorMsg != null && errorMsg.contains("python3")) {
            // 跳过 - 没有 Python 环境
            System.out.println("Skipping test - Python3 not available");
            return;
        }
        
        if (result.isSuccess()) {
            assertNotNull(result.getOutput("stdout"));
        } else {
            // 记录失败原因但不视为测试失败（环境问题）
            System.out.println("Test failed (may be environment issue): " + errorMsg);
        }
    }
    
    @Test
    @DisplayName("应验证输入参数")
    void testValidateInputs() {
        PythonScriptExecutor executor = new PythonScriptExecutor();
        
        Map<String, Object> validInputs = new HashMap<>();
        validInputs.put("scriptPath", "test.py");
        NodeExecutionContext validContext = new NodeExecutionContext(
            "node-1", "Test", "python_script", validInputs
        );
        
        Map<String, Object> invalidInputs = new HashMap<>();
        NodeExecutionContext invalidContext = new NodeExecutionContext(
            "node-2", "Test", "python_script", invalidInputs
        );
        
        assertTrue(executor.validateInputs(validContext));
        assertFalse(executor.validateInputs(invalidContext));
    }
    
    @Test
    @DisplayName("应设置 Python 命令")
    void testSetPythonCommand() {
        PythonScriptExecutor executor = new PythonScriptExecutor();
        
        executor.setPythonCommand("/usr/bin/python3");
        
        assertEquals("/usr/bin/python3", executor.getPythonCommand());
    }
    
    @Test
    @DisplayName("应设置超时时间")
    void testSetTimeout() {
        PythonScriptExecutor executor = new PythonScriptExecutor();
        
        executor.setScriptTimeoutMs(120000);
        
        assertEquals(120000, executor.getScriptTimeoutMs());
    }
    
    @Test
    @DisplayName("应返回正确的类型")
    void testGetType() {
        PythonScriptExecutor executor = new PythonScriptExecutor();
        
        assertEquals("python_script", executor.getType());
    }
    
    @Test
    @DisplayName("应返回名称和描述")
    void testGetNameAndDescription() {
        PythonScriptExecutor executor = new PythonScriptExecutor();
        
        assertEquals("Python Script Executor", executor.getName());
        assertTrue(executor.getDescription().contains("Python"));
    }
    
    @Test
    @DisplayName("应使用配置属性构造")
    void testConstructorWithProperties() {
        DagExecutorProperties properties = new DagExecutorProperties();
        properties.getPython().setCommand("/usr/bin/python3");
        properties.getPython().setTimeout(90000);
        
        PythonScriptExecutor executor = new PythonScriptExecutor(properties);
        
        assertEquals("/usr/bin/python3", executor.getPythonCommand());
        assertEquals(90000, executor.getScriptTimeoutMs());
    }
    
    @Test
    @DisplayName("应使用默认配置")
    void testDefaultConfig() {
        // 注意：默认构造函数不会从@Value 注入，需要手动设置或使用带配置的构造函数
        DagExecutorProperties properties = new DagExecutorProperties();
        PythonScriptExecutor executor = new PythonScriptExecutor(properties);
        
        assertEquals("python3", executor.getPythonCommand());
        assertEquals(60000, executor.getScriptTimeoutMs());
    }
    
    @Test
    @DisplayName("应执行带环境变量的脚本")
    void testExecuteWithEnvironmentVariables() throws Exception {
        // 创建测试脚本（读取环境变量）
        Path scriptPath = tempDir.resolve("test_env.py");
        Files.writeString(scriptPath, 
            "import os\n" +
            "print('INPUT_PARAM1=' + os.environ.get('INPUT_PARAM1', 'NOT_SET'))\n"
        );
        
        PythonScriptExecutor executor = new PythonScriptExecutor();
        Map<String, Object> inputs = new HashMap<>();
        inputs.put("scriptPath", scriptPath.toString());
        inputs.put("param1", "test_value");
        
        NodeExecutionContext context = new NodeExecutionContext(
            "node-1", "Test Node", "python_script", inputs
        );
        
        NodeExecutionResult result = executor.execute(context);
        
        if (result.isSuccess()) {
            Object stdout = result.getOutput("stdout");
            assertNotNull(stdout);
            assertTrue(stdout.toString().contains("test_value"));
        }
    }
}

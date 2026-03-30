package com.ben.dagscheduler.executor;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.HashMap;
import java.util.Random;

import org.springframework.stereotype.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.ben.dagscheduler.spi.NodeExecutor;
import com.ben.dagscheduler.spi.NodeExecutionContext;
import com.ben.dagscheduler.spi.NodeExecutionResult;
import com.ben.dagscheduler.annotation.NodeComponent;

/**
 * 模拟视频处理执行器
 * 
 * 用于测试的视频处理模拟执行器，不实际处理视频
 * 
 * @author Ben
 * @since 0.1.0
 */
@Component
@NodeComponent(value = "mock_video", name = "Mock Video Executor", description = "模拟视频处理执行器用于测试")
public class MockVideoExecutor implements NodeExecutor {
    
    private static final Logger logger = LoggerFactory.getLogger(MockVideoExecutor.class);
    
    private final Random random = new Random();
    
    /**
     * 模拟执行延迟（毫秒）
     */
    private long simulationDelayMs = 100;
    
    /**
     * 失败率（0-1 之间）
     */
    private double failureRate = 0.0;
    
    @Override
    public String getType() {
        return "mock_video";
    }
    
    @Override
    public String getName() {
        return "Mock Video Executor";
    }
    
    @Override
    public String getDescription() {
        return "Simulates video processing for testing purposes";
    }
    
    @Override
    public NodeExecutionResult execute(NodeExecutionContext context) {
        LocalDateTime startTime = LocalDateTime.now();
        
        logger.info("Starting mock video processing: {}", context.getNodeId());
        
        // 模拟延迟
        try {
            Thread.sleep(simulationDelayMs);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return NodeExecutionResult.failed(
                context.getNodeId(),
                "Execution interrupted",
                null,
                startTime,
                LocalDateTime.now()
            );
        }
        
        // 检查是否应该模拟失败
        if (random.nextDouble() < failureRate) {
            logger.warn("Simulated failure for node: {}", context.getNodeId());
            return NodeExecutionResult.failed(
                context.getNodeId(),
                "Simulated video processing failure",
                null,
                startTime,
                LocalDateTime.now()
            );
        }
        
        // 获取输入参数
        String videoUrl = context.getInput("videoUrl", String.class);
        String outputFormat = context.getInput("outputFormat", String.class);
        Integer quality = context.getInput("quality", Integer.class);
        
        // 模拟处理结果
        Map<String, Object> outputs = new HashMap<>();
        outputs.put("status", "completed");
        outputs.put("videoUrl", videoUrl);
        outputs.put("outputFormat", outputFormat != null ? outputFormat : "mp4");
        outputs.put("quality", quality != null ? quality : 1080);
        outputs.put("processedAt", LocalDateTime.now().toString());
        outputs.put("duration", random.nextInt(1000) + "ms");
        outputs.put("outputPath", "/output/video_" + System.currentTimeMillis() + ".mp4");
        
        LocalDateTime endTime = LocalDateTime.now();
        
        logger.info("Mock video processing completed: {}", context.getNodeId());
        
        return NodeExecutionResult.success(context.getNodeId(), outputs, startTime, endTime);
    }
    
    @Override
    public boolean validateInputs(NodeExecutionContext context) {
        // 模拟执行器不强制要求输入
        return true;
    }
    
    /**
     * 设置模拟延迟
     */
    public void setSimulationDelayMs(long simulationDelayMs) {
        this.simulationDelayMs = simulationDelayMs;
    }
    
    /**
     * 设置失败率
     */
    public void setFailureRate(double failureRate) {
        this.failureRate = Math.max(0.0, Math.min(1.0, failureRate));
    }
    
    @Override
    public void init() {
        logger.info("MockVideoExecutor initialized");
    }
    
    @Override
    public void destroy() {
        logger.info("MockVideoExecutor destroyed");
    }
}

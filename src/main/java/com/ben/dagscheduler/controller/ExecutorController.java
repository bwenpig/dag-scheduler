package com.ben.dagscheduler.controller;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ben.dagscheduler.service.ExecutorRegistrationService;
import com.ben.dagscheduler.registry.ExecutorRegistry;
import com.ben.dagscheduler.registry.ExecutorRegistry.ExecutorInfo;

/**
 * 执行器管理 REST API Controller
 * 
 * 提供执行器的注册、注销、启用/禁用等管理功能
 * 
 * @author Ben
 * @since 0.1.0
 */
@RestController
@RequestMapping("/api/executors")
public class ExecutorController {
    
    private final ExecutorRegistrationService registrationService;
    
    /**
     * 构造器
     * 
     * @param registrationService 执行器注册服务
     */
    @Autowired
    public ExecutorController(ExecutorRegistrationService registrationService) {
        this.registrationService = registrationService;
    }
    
    /**
     * 获取所有执行器
     * 
     * @return 执行器列表
     */
    @GetMapping
    public ResponseEntity<Map<String, Object>> getAllExecutors() {
        ExecutorRegistry registry = registrationService.getRegistry();
        Map<String, Object> response = new HashMap<>();
        response.put("total", registry.size());
        response.put("executors", registry.getExecutorInfos());
        response.put("disabled", registrationService.getDisabledExecutors());
        
        return ResponseEntity.ok(response);
    }
    
    /**
     * 获取特定执行器
     * 
     * @param type 执行器类型
     * @return 执行器信息
     */
    @GetMapping("/{type}")
    public ResponseEntity<Map<String, Object>> getExecutor(@PathVariable String type) {
        ExecutorRegistry registry = registrationService.getRegistry();
        
        if (!registry.hasExecutor(type)) {
            return ResponseEntity.notFound().build();
        }
        
        Map<String, Object> response = new HashMap<>();
        ExecutorInfo info = registry.getExecutorInfos().get(type);
        response.put("type", type);
        response.put("name", info != null ? info.getName() : type);
        response.put("description", info != null ? info.getDescription() : "");
        response.put("className", info != null ? info.getClassName() : "");
        response.put("enabled", registrationService.isExecutorEnabled(type));
        
        return ResponseEntity.ok(response);
    }
    
    /**
     * 禁用执行器
     * 
     * @param type 执行器类型
     * @return 操作结果
     */
    @PostMapping("/{type}/disable")
    public ResponseEntity<Map<String, Object>> disableExecutor(@PathVariable String type) {
        Map<String, Object> response = new HashMap<>();
        
        boolean success = registrationService.disableExecutor(type);
        
        if (success) {
            response.put("success", true);
            response.put("message", "Executor disabled: " + type);
            return ResponseEntity.ok(response);
        } else {
            response.put("success", false);
            response.put("message", "Failed to disable executor: " + type);
            return ResponseEntity.badRequest().body(response);
        }
    }
    
    /**
     * 启用执行器
     * 
     * @param type 执行器类型
     * @return 操作结果
     */
    @PostMapping("/{type}/enable")
    public ResponseEntity<Map<String, Object>> enableExecutor(@PathVariable String type) {
        Map<String, Object> response = new HashMap<>();
        
        boolean success = registrationService.enableExecutor(type);
        
        if (success) {
            response.put("success", true);
            response.put("message", "Executor enabled: " + type);
            return ResponseEntity.ok(response);
        } else {
            response.put("success", false);
            response.put("message", "Failed to enable executor: " + type);
            return ResponseEntity.badRequest().body(response);
        }
    }
    
    /**
     * 注销执行器
     * 
     * @param type 执行器类型
     * @return 操作结果
     */
    @DeleteMapping("/{type}")
    public ResponseEntity<Map<String, Object>> unregisterExecutor(@PathVariable String type) {
        Map<String, Object> response = new HashMap<>();
        
        boolean success = registrationService.unregisterExecutor(type);
        
        if (success) {
            response.put("success", true);
            response.put("message", "Executor unregistered: " + type);
            return ResponseEntity.ok(response);
        } else {
            response.put("success", false);
            response.put("message", "Failed to unregister executor: " + type);
            return ResponseEntity.badRequest().body(response);
        }
    }
    
    /**
     * 获取已注册类型列表
     * 
     * @return 类型集合
     */
    @GetMapping("/types")
    public ResponseEntity<Map<String, Object>> getRegisteredTypes() {
        ExecutorRegistry registry = registrationService.getRegistry();
        Set<String> types = registry.getRegisteredTypes();
        
        Map<String, Object> response = new HashMap<>();
        response.put("types", types);
        response.put("count", types.size());
        
        return ResponseEntity.ok(response);
    }
}

package com.ben.dagscheduler.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * DAG 执行器配置属性
 * 
 * 集中管理所有执行器相关的配置项
 * 
 * @author Ben
 * @since 0.1.0
 */
@Component
@ConfigurationProperties(prefix = "dag.executor")
public class DagExecutorProperties {
    
    /**
     * Python 执行器配置
     */
    private PythonProperties python = new PythonProperties();
    
    /**
     * 远程执行器配置
     */
    private RemoteProperties remote = new RemoteProperties();
    
    /**
     * Python 执行器配置
     */
    public static class PythonProperties {
        
        /**
         * Python 命令路径
         */
        private String command = "python3";
        
        /**
         * 脚本超时时间（毫秒）
         */
        private long timeout = 60000;
        
        public String getCommand() {
            return command;
        }
        
        public void setCommand(String command) {
            this.command = command;
        }
        
        public long getTimeout() {
            return timeout;
        }
        
        public void setTimeout(long timeout) {
            this.timeout = timeout;
        }
    }
    
    /**
     * 远程执行器配置
     */
    public static class RemoteProperties {
        
        /**
         * 远程服务 URL
         */
        private String url;
        
        /**
         * 超时时间（毫秒）
         */
        private long timeout = 30000;
        
        /**
         * 最大重试次数
         */
        private int maxRetries = 3;
        
        /**
         * API Key 认证
         */
        private String apiKey;
        
        /**
         * 连接池大小
         */
        private int connectionPoolSize = 10;
        
        public String getUrl() {
            return url;
        }
        
        public void setUrl(String url) {
            this.url = url;
        }
        
        public long getTimeout() {
            return timeout;
        }
        
        public void setTimeout(long timeout) {
            this.timeout = timeout;
        }
        
        public int getMaxRetries() {
            return maxRetries;
        }
        
        public void setMaxRetries(int maxRetries) {
            this.maxRetries = maxRetries;
        }
        
        public String getApiKey() {
            return apiKey;
        }
        
        public void setApiKey(String apiKey) {
            this.apiKey = apiKey;
        }
        
        public int getConnectionPoolSize() {
            return connectionPoolSize;
        }
        
        public void setConnectionPoolSize(int connectionPoolSize) {
            this.connectionPoolSize = connectionPoolSize;
        }
    }
    
    public PythonProperties getPython() {
        return python;
    }
    
    public void setPython(PythonProperties python) {
        this.python = python;
    }
    
    public RemoteProperties getRemote() {
        return remote;
    }
    
    public void setRemote(RemoteProperties remote) {
        this.remote = remote;
    }
}

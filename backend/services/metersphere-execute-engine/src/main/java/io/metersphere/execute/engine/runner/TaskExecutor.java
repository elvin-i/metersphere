package io.metersphere.execute.engine.runner;

import io.metersphere.execute.engine.config.ExecuteEngineConfig;
import io.metersphere.execute.engine.listener.ResultListener;
import io.metersphere.sdk.dto.api.result.TaskResultDTO;
import io.metersphere.sdk.dto.api.task.TaskInfo;
import io.metersphere.sdk.dto.api.task.TaskItem;
import io.metersphere.sdk.dto.api.task.TaskRequestDTO;
import io.metersphere.sdk.util.LogUtils;
import org.apache.jmeter.engine.StandardJMeterEngine;
import org.apache.jmeter.save.SaveService;
import org.apache.jorphan.collections.HashTree;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class TaskExecutor {

    private final TaskRequestDTO taskRequest;
    private final boolean isDebug;
    private final List<ResultListener> listeners = new ArrayList<>();
    private volatile boolean stopped = false;
    private StandardJMeterEngine engine;
    private final Map<String, Object> context = new ConcurrentHashMap<>();

    public TaskExecutor(TaskRequestDTO taskRequest, boolean isDebug) {
        this.taskRequest = taskRequest;
        this.isDebug = isDebug;
    }

    public TaskResultDTO execute() {
        TaskInfo taskInfo = taskRequest.getTaskInfo();
        TaskItem taskItem = taskRequest.getTaskItem();
        
        LogUtils.info("Starting task execution: taskId={}, reportId={}", taskInfo.getTaskId(), taskItem.getReportId());
        
        TaskResultDTO result = new TaskResultDTO();
        result.setRequest(taskRequest);
        
        try {
            engine = new StandardJMeterEngine();
            
            engine.configure(getTestPlanHashTree());
            
            if (isDebug) {
                runDebugMode(result);
            } else {
                runNormalMode(result);
            }
            
            result.setHasEnded(true);
            notifyListeners(result);
            
        } catch (Exception e) {
            LogUtils.error("Task execution error", e);
            result.setHasEnded(true);
            result.setConsole("Execution error: " + e.getMessage());
        } finally {
            if (engine != null) {
                engine.stopTest();
                engine.exit();
            }
        }
        
        return result;
    }

    private HashTree getTestPlanHashTree() throws Exception {
        String scriptKey = taskRequest.getTaskItem().getId();
        
        String script = ExecuteEngineConfig.getRedisTemplate().opsForValue().get(scriptKey);
        
        if (script == null) {
            throw new RuntimeException("Test script not found in cache: " + scriptKey);
        }
        
        File tempFile = File.createTempFile("test_", ".jmx");
        try {
            java.nio.file.Files.write(tempFile.toPath(), script.getBytes());
            return SaveService.loadTree(tempFile);
        } finally {
            if (tempFile.exists()) {
                tempFile.delete();
            }
        }
    }

    private void runDebugMode(TaskResultDTO result) {
        context.put("debug", true);
        context.put("result", result);
        
        engine.run();
    }

    private void runNormalMode(TaskResultDTO result) {
        context.put("debug", false);
        context.put("result", result);
        
        engine.run();
    }

    public void stop() {
        stopped = true;
        if (engine != null) {
            engine.stopTest();
        }
    }

    public String getTaskItemId() {
        return taskRequest.getTaskItem().getId();
    }

    public void addResultListener(ResultListener listener) {
        listeners.add(listener);
    }

    private void notifyListeners(TaskResultDTO result) {
        for (ResultListener listener : listeners) {
            try {
                listener.onResult(result);
            } catch (Exception e) {
                LogUtils.error("Result listener error", e);
            }
        }
    }

    public Map<String, Object> getContext() {
        return context;
    }
}

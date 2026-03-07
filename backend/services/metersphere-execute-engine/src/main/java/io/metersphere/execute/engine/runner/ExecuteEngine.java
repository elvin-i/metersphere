package io.metersphere.execute.engine.runner;

import io.metersphere.execute.engine.config.ExecuteEngineConfig;
import io.metersphere.execute.engine.listener.ResultListener;
import io.metersphere.execute.engine.queue.TaskQueue;
import io.metersphere.sdk.dto.api.result.TaskResultDTO;
import io.metersphere.sdk.dto.api.task.TaskBatchRequestDTO;
import io.metersphere.sdk.dto.api.task.TaskInfo;
import io.metersphere.sdk.dto.api.task.TaskItem;
import io.metersphere.sdk.dto.api.task.TaskRequestDTO;
import io.metersphere.sdk.util.LogUtils;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.concurrent.*;

@Component
public class ExecuteEngine {

    private static final TaskQueue taskQueue = TaskQueue.getInstance();
    private static final Map<String, Future<TaskResultDTO>> runningTasks = new ConcurrentHashMap<>();
    private static final Map<String, TaskExecutor> taskExecutors = new ConcurrentHashMap<>();

    public static void execute(TaskRequestDTO taskRequest, boolean isDebug) {
        TaskInfo taskInfo = taskRequest.getTaskInfo();
        taskInfo.setRealTime(isDebug);
        
        String taskId = taskInfo.getTaskId();
        
        TaskExecutor executor = new TaskExecutor(taskRequest, isDebug);
        taskExecutors.put(taskId, executor);
        
        Future<TaskResultDTO> future = ExecuteEngineConfig.getExecutorService().submit(() -> {
            try {
                return executor.execute();
            } catch (Exception e) {
                LogUtils.error("Task execution failed: " + taskId, e);
                throw new RuntimeException(e);
            }
        });
        
        runningTasks.put(taskId, future);
        
        if (!isDebug) {
            taskQueue.addTask(taskId);
        }
    }

    public static void batchExecute(TaskBatchRequestDTO batchRequest) {
        List<TaskItem> taskItems = batchRequest.getTaskItems();
        TaskInfo taskInfo = batchRequest.getTaskInfo();
        
        String parentTaskId = taskInfo.getTaskId();
        CountDownLatch latch = new CountDownLatch(taskItems.size());
        
        for (TaskItem taskItem : taskItems) {
            TaskRequestDTO taskRequest = new TaskRequestDTO();
            taskRequest.setTaskInfo(taskInfo);
            taskRequest.setTaskItem(taskItem);
            
            ExecuteEngineConfig.getExecutorService().submit(() -> {
                try {
                    execute(taskRequest, false);
                } finally {
                    latch.countDown();
                }
            });
        }
        
        try {
            latch.await();
        } catch (InterruptedException e) {
            LogUtils.error("Batch execution interrupted", e);
            Thread.currentThread().interrupt();
        }
    }

    public static void stop(String taskId) {
        TaskExecutor executor = taskExecutors.get(taskId);
        if (executor != null) {
            executor.stop();
        }
        Future<?> future = runningTasks.get(taskId);
        if (future != null) {
            future.cancel(true);
        }
        taskQueue.removeTask(taskId);
        runningTasks.remove(taskId);
        taskExecutors.remove(taskId);
    }

    public static void stopTaskItem(String taskItemId) {
        for (Map.Entry<String, TaskExecutor> entry : taskExecutors.entrySet()) {
            TaskExecutor executor = entry.getValue();
            if (executor.getTaskItemId().equals(taskItemId)) {
                executor.stop();
                break;
            }
        }
    }

    public static TaskResultDTO getResult(String taskId) {
        Future<TaskResultDTO> future = runningTasks.get(taskId);
        if (future != null) {
            try {
                return future.get();
            } catch (Exception e) {
                LogUtils.error("Get task result failed: " + taskId, e);
                return null;
            }
        }
        return null;
    }

    public static boolean isTaskRunning(String taskId) {
        Future<?> future = runningTasks.get(taskId);
        return future != null && !future.isDone();
    }

    public static void registerResultListener(String taskId, ResultListener listener) {
        TaskExecutor executor = taskExecutors.get(taskId);
        if (executor != null) {
            executor.addResultListener(listener);
        }
    }
}

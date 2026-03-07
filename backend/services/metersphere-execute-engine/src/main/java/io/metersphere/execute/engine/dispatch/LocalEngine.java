package io.metersphere.execute.engine.dispatch;

import io.metersphere.execute.engine.runner.ExecuteEngine;
import io.metersphere.sdk.dto.api.task.TaskBatchRequestDTO;
import io.metersphere.sdk.dto.api.task.TaskRequestDTO;
import io.metersphere.sdk.util.LogUtils;

public class LocalEngine {

    public static void runApi(TaskRequestDTO taskRequest, Object testResourceDTO) {
        LogUtils.info("Local engine run API: taskId={}", taskRequest.getTaskInfo().getTaskId());
        
        ExecuteEngine.execute(taskRequest, false);
    }

    public static void debugApi(TaskRequestDTO taskRequest, Object testResourceDTO) {
        LogUtils.info("Local engine debug API: taskId={}", taskRequest.getTaskInfo().getTaskId());
        
        ExecuteEngine.execute(taskRequest, true);
    }

    public static void batchRunApi(TaskBatchRequestDTO taskRequest, Object testResourceDTO) {
        LogUtils.info("Local engine batch run API: taskSize={}", taskRequest.getTaskItems().size());
        
        ExecuteEngine.batchExecute(taskRequest);
    }

    public static void stopApiTask(String taskId) {
        LogUtils.info("Local engine stop task: taskId={}", taskId);
        ExecuteEngine.stop(taskId);
    }

    public static void stopApiTaskItem(String taskItemId) {
        LogUtils.info("Local engine stop task item: taskItemId={}", taskItemId);
        ExecuteEngine.stopTaskItem(taskItemId);
    }

    public static boolean validateNamespaceExists(Object testResourceDTO) {
        return true;
    }
}

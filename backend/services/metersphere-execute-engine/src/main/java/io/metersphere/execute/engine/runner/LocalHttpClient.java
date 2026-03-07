package io.metersphere.execute.engine.runner;

import io.metersphere.sdk.dto.api.result.TaskResultDTO;
import io.metersphere.sdk.dto.api.task.TaskBatchRequestDTO;
import io.metersphere.sdk.dto.api.task.TaskRequestDTO;
import io.metersphere.sdk.util.LogUtils;

public class LocalHttpClient {

    public static String getEndpoint(String ip, String port) {
        return String.format("http://%s:%s", ip, port);
    }

    public static void debugApi(String endpoint, TaskRequestDTO taskRequest) {
        LogUtils.info("Local debug API execution: endpoint={}, taskId={}", endpoint, taskRequest.getTaskInfo().getTaskId());
        ExecuteEngine.execute(taskRequest, true);
    }

    public static void runApi(String endpoint, TaskRequestDTO taskRequest) {
        LogUtils.info("Local run API execution: endpoint={}, taskId={}", endpoint, taskRequest.getTaskInfo().getTaskId());
        ExecuteEngine.execute(taskRequest, false);
    }

    public static void batchRunApi(String endpoint, TaskBatchRequestDTO taskRequest) {
        LogUtils.info("Local batch run API execution: endpoint={}, taskSize={}", endpoint, taskRequest.getTaskItems().size());
        ExecuteEngine.batchExecute(taskRequest);
    }

    public static void stopApiTask(String endpoint, String taskId) {
        LogUtils.info("Stop API task: endpoint={}, taskId={}", endpoint, taskId);
        ExecuteEngine.stop(taskId);
    }

    public static void stopApiTaskItem(String endpoint, String taskItemId) {
        LogUtils.info("Stop API task item: endpoint={}, taskItemId={}", endpoint, taskItemId);
        ExecuteEngine.stopTaskItem(taskItemId);
    }
}

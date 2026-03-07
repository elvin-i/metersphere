package io.metersphere.execute.engine.listener;

import io.metersphere.sdk.dto.api.result.TaskResultDTO;
import io.metersphere.sdk.dto.api.task.TaskInfo;
import io.metersphere.sdk.util.LogUtils;
import org.springframework.stereotype.Component;

@Component
public class ResultCollector implements ResultListener {

    @Override
    public void onResult(TaskResultDTO result) {
        TaskInfo taskInfo = result.getRequest().getTaskInfo();
        String taskId = taskInfo.getTaskId();
        
        LogUtils.info("Task completed: taskId={}, reportId={}", taskId, result.getRequest().getTaskItem().getReportId());
        
        executeEngineResultHandler(result);
    }

    @Override
    public void onError(Throwable error) {
        LogUtils.error("Task execution error", error);
    }

    private void executeEngineResultHandler(TaskResultDTO result) {
        TaskInfo taskInfo = result.getRequest().getTaskInfo();
        
        boolean isRealTime = Boolean.TRUE.equals(taskInfo.getRealTime());
        
        if (isRealTime) {
            handleRealtimeResult(result);
        } else {
            handleBatchResult(result);
        }
    }

    private void handleRealtimeResult(TaskResultDTO result) {
        // For debug mode, send results directly to callback
        LogUtils.debug("Realtime result for task: {}", result.getRequest().getTaskInfo().getTaskId());
    }

    private void handleBatchResult(TaskResultDTO result) {
        // For normal mode, process and store results
        LogUtils.info("Batch result processed for task: {}", result.getRequest().getTaskInfo().getTaskId());
    }
}

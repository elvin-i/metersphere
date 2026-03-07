package io.metersphere.execute.engine.listener;

import io.metersphere.sdk.dto.api.result.TaskResultDTO;

public interface ResultListener {
    
    void onResult(TaskResultDTO result);
    
    void onError(Throwable error);
    
    default void onProgress(int percentage) {
    }
}

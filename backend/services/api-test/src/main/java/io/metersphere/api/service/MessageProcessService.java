package io.metersphere.api.service;

import io.metersphere.api.invoker.ApiExecuteCallbackServiceInvoker;
import io.metersphere.api.mapper.ApiReportMapper;
import io.metersphere.api.mapper.ApiScenarioReportMapper;
import io.metersphere.api.service.definition.ApiTestCaseBatchRunService;
import io.metersphere.api.service.queue.ApiExecutionQueueService;
import io.metersphere.api.service.scenario.ApiScenarioBatchRunService;
import io.metersphere.sdk.constants.ApiExecuteResourceType;
import io.metersphere.sdk.constants.ExecStatus;
import io.metersphere.sdk.constants.ResultStatus;
import io.metersphere.sdk.dto.api.notice.ApiNoticeDTO;
import io.metersphere.sdk.dto.queue.ExecutionQueue;
import io.metersphere.sdk.dto.queue.ExecutionQueueDetail;
import io.metersphere.sdk.util.EnumValidator;
import io.metersphere.sdk.util.LogUtils;
import jakarta.annotation.Resource;
import org.apache.commons.lang3.BooleanUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

/**
 * Message processing service for API test execution completion.
 * Handles notice processing, serial task execution, and collection switching.
 * Can be invoked both by Kafka listener and directly by LocalExecuteEngine.
 */
@Service
public class MessageProcessService {
    @Resource
    private ApiReportSendNoticeService apiReportSendNoticeService;
    @Resource
    private ApiExecutionQueueService apiExecutionQueueService;
    @Resource
    private ApiBatchRunBaseService apiBatchRunBaseService;
    @Resource
    private ApiTestCaseBatchRunService apiTestCaseBatchRunService;
    @Resource
    private ApiScenarioBatchRunService apiScenarioBatchRunService;
    @Resource
    private ApiReportMapper apiReportMapper;
    @Resource
    private ApiScenarioReportMapper apiScenarioReportMapper;

    /**
     * Process API test execution completion message.
     * Sends notifications, executes next serial task, and switches to next collection.
     *
     * @param dto ApiNoticeDTO containing execution result information
     */
    public void processMessage(ApiNoticeDTO dto) {
        try {
            // Check if execution should be stopped (integrated report with stopped status)
            if (BooleanUtils.isTrue(dto.getRunModeConfig().isIntegratedReport())) {
                ApiExecuteResourceType resourceType = EnumValidator.validateEnum(ApiExecuteResourceType.class, dto.getResourceType());
                boolean isStop = switch (resourceType) {
                    case API_CASE, TEST_PLAN_API_CASE, PLAN_RUN_API_CASE ->
                            StringUtils.equals(apiReportMapper.selectByPrimaryKey(dto.getReportId()).getExecStatus(), ExecStatus.STOPPED.name())
                                    && deleteQueue(dto.getQueueId());
                    case API_SCENARIO, TEST_PLAN_API_SCENARIO, PLAN_RUN_API_SCENARIO ->
                            StringUtils.equals(apiScenarioReportMapper.selectByPrimaryKey(dto.getReportId()).getExecStatus(), ExecStatus.STOPPED.name())
                                    && deleteQueue(dto.getQueueId());
                    default -> false;
                };

                if (isStop) {
                    return;
                }
            } else {
                // Send notification for non-integrated reports
                try {
                    apiReportSendNoticeService.sendNotice(dto);
                } catch (Exception e) {
                    LogUtils.error(e);
                }
            }

            // Execute next serial task
            if (dto.getRunModeConfig().isSerial()) {
                executeNextTask(dto);
            }

            // Execute next collection
            executeNextCollection(dto);
        } catch (Exception e) {
            LogUtils.error("Error processing message: {}", e);
        }
    }

    /**
     * Execute the next test collection if current collection is complete.
     *
     * @param dto ApiNoticeDTO containing execution information
     */
    private void executeNextCollection(ApiNoticeDTO dto) {
        if (BooleanUtils.isTrue(dto.getChildCollectionExecuteOver()) || isStopOnFailure(dto)) {
            ApiExecuteCallbackServiceInvoker.executeNextCollection(dto, isStopOnFailure(dto));
        }
    }

    /**
     * Delete execution queue.
     *
     * @param queueId Queue ID to delete
     * @return true if deletion successful
     */
    private boolean deleteQueue(String queueId) {
        apiExecutionQueueService.deleteQueue(queueId);
        return true;
    }

    /**
     * Execute the next serial task in the queue.
     *
     * @param dto ApiNoticeDTO containing execution information
     */
    private void executeNextTask(ApiNoticeDTO dto) {
        try {
            ExecutionQueue queue = apiExecutionQueueService.getQueue(dto.getQueueId());
            if (queue == null) {
                return;
            }

            if (isStopOnFailure(dto)) {
                ApiExecuteResourceType resourceType = EnumValidator.validateEnum(ApiExecuteResourceType.class, queue.getResourceType());
                if (resourceType != ApiExecuteResourceType.PLAN_RUN_API_SCENARIO && resourceType != ApiExecuteResourceType.PLAN_RUN_API_CASE) {
                    apiBatchRunBaseService.updateTaskCompletedStatus(queue.getTaskId(), ResultStatus.ERROR.name());
                }
                updateStopOnFailureIntegratedReport(dto, queue, resourceType);
                apiExecutionQueueService.deleteQueue(queue.getQueueId());
                ApiExecuteCallbackServiceInvoker.stopCollectionOnFailure(dto.getResourceType(), dto.getParentQueueId());
            } else {
                ExecutionQueueDetail nextDetail = apiExecutionQueueService.getNextDetail(dto.getQueueId());
                if (nextDetail != null) {
                    ApiExecuteCallbackServiceInvoker.executeNextTask(queue.getResourceType(), queue, nextDetail);
                }
            }
        } catch (Exception e) {
            if (StringUtils.isNotBlank(dto.getQueueId())) {
                apiExecutionQueueService.deleteQueue(dto.getQueueId());
            }
            if (StringUtils.isNotBlank(dto.getParentQueueId())) {
                apiExecutionQueueService.deleteQueue(dto.getParentQueueId());
            }
            LogUtils.error("Error executing next task: {}", e);
        }
    }

    /**
     * Update integrated report status for failed stop mode.
     *
     * @param dto ApiNoticeDTO containing execution information
     * @param queue ExecutionQueue
     * @param resourceType API execution resource type
     */
    private void updateStopOnFailureIntegratedReport(ApiNoticeDTO dto, ExecutionQueue queue, ApiExecuteResourceType resourceType) {
        if (dto.getRunModeConfig().isIntegratedReport()) {
            switch (resourceType) {
                case API_CASE -> apiTestCaseBatchRunService.updateStopOnFailureApiReport(queue);
                case API_SCENARIO -> apiScenarioBatchRunService.updateStopOnFailureReport(queue);
                default -> {
                }
            }
        }
    }

    /**
     * Check if stop on failure condition is met.
     *
     * @param dto ApiNoticeDTO containing execution information
     * @return true if stop on failure is enabled and report status is ERROR
     */
    private boolean isStopOnFailure(ApiNoticeDTO dto) {
        return BooleanUtils.isTrue(dto.getRunModeConfig().getStopOnFailure()) && StringUtils.equals(dto.getReportStatus(), ResultStatus.ERROR.name());
    }
}

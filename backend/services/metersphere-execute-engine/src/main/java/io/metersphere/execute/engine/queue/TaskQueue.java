package io.metersphere.execute.engine.queue;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class TaskQueue {

    private static final TaskQueue instance = new TaskQueue();
    private final Set<String> runningTasks = ConcurrentHashMap.newKeySet();

    private TaskQueue() {
    }

    public static TaskQueue getInstance() {
        return instance;
    }

    public void addTask(String taskId) {
        runningTasks.add(taskId);
    }

    public void removeTask(String taskId) {
        runningTasks.remove(taskId);
    }

    public boolean contains(String taskId) {
        return runningTasks.contains(taskId);
    }

    public int size() {
        return runningTasks.size();
    }

    public Set<String> getAllTasks() {
        return runningTasks;
    }
}

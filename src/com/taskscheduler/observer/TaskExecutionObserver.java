package com.taskscheduler.observer;

import com.taskscheduler.model.ScheduledTask;

public interface TaskExecutionObserver
{
    void onTaskStarted(ScheduledTask task);

    void onTaskCompeted(ScheduledTask task);

    void onTaskFailed(ScheduledTask task, Exception e);

}

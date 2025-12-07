package com.taskscheduler.model;

import com.taskscheduler.strategy.SchedulingStrategy;
import com.taskscheduler.task.Task;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

public class ScheduledTask implements Comparable<ScheduledTask>
{
    private final String id;
    private final Task task;
    private final SchedulingStrategy strategy;
    private LocalDateTime nextExecutionTime;
    private LocalDateTime lastExecutionTime;

    public ScheduledTask(Task task, SchedulingStrategy strategy)
    {
        this.id = UUID.randomUUID().toString();
        this.task = task;
        this.strategy = strategy;
        updateNextExecutionTime();
    }


    public void updateNextExecutionTime()
    {
        Optional<LocalDateTime> nextTime = strategy.getNextExecutionTime(lastExecutionTime);
        this.nextExecutionTime = nextTime.orElse(null);
    }

    public void updateLastExecutionTime()
    {
        this.lastExecutionTime = nextExecutionTime;
    }

    @Override
    public int compareTo(ScheduledTask otherTask)
    {
        return this.nextExecutionTime.compareTo(otherTask.nextExecutionTime);
    }

    public boolean hasMoreExecutions()
    {
        return nextExecutionTime != null;
    }

    public String getId()
    {
        return id;
    }

    public Task getTask()
    {
        return task;
    }

    public SchedulingStrategy getStrategy()
    {
        return strategy;
    }

    public LocalDateTime getNextExecutionTime()
    {
        return nextExecutionTime;
    }

    public LocalDateTime getLastExecutionTime()
    {
        return lastExecutionTime;
    }
}

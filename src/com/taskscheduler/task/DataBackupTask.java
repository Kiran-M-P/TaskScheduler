package com.taskscheduler.task;

import java.time.LocalTime;

public class DataBackupTask implements Task
{
    private final String source;
    private final String destination;

    public DataBackupTask(String source, String destination)
    {
        this.source = source;
        this.destination = destination;
    }

    @Override
    public void execute()
    {
        System.out.println("Executing DataBackupTask : " +
                "Backing up data from " + source + " to " + destination + " time : " + LocalTime.now());

        System.out.println("DataBackupTask completed. time : " + LocalTime.now());
    }
}

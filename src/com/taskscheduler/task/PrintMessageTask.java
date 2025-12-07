package com.taskscheduler.task;

import java.time.LocalTime;

public class PrintMessageTask implements Task
{
    private final String message;


    public PrintMessageTask(String message)
    {
        this.message = message;
    }

    @Override
    public void execute()
    {
        System.out.println("Executing PrintMessageTask. message : " + message + " time : " + LocalTime.now());
    }
}

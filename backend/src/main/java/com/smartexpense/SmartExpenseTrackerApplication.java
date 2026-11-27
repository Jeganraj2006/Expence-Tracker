package com.smartexpense;

import java.util.TimeZone;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class SmartExpenseTrackerApplication {
    public static void main(String[] args) {
        // PostgreSQL accepts the standard IANA UTC identifier on every supported platform.
        // This also avoids deprecated operating-system zone aliases such as Asia/Calcutta.
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
        SpringApplication.run(SmartExpenseTrackerApplication.class, args);
    }
}

package com.instantlottery;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class InstantLotteryApplication {

    public static void main(String[] args) {
        SpringApplication.run(InstantLotteryApplication.class, args);
    }
}

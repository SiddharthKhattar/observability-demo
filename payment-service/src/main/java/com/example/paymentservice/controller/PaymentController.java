package com.example.paymentservice.controller;

import java.util.Random;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@RestController
@RequestMapping("/payment")
public class PaymentController {

    private static final Logger log =
            LoggerFactory.getLogger(PaymentController.class);

    private final Random random = new Random();

    @GetMapping("/process")
    public ResponseEntity<String> processPayment() throws InterruptedException {

        System.out.println("PAYMENT CONTROLLER HIT");
        log.info("Payment request received");

        log.info("Payment request received");

        int chance = random.nextInt(10);

        if (chance < 2) {

            log.error("Payment gateway timeout simulated");

            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("FATAL: Payment Gateway Timeout");
        }

        if (chance < 5) {
            log.warn("Simulating slow payment processing");
            Thread.sleep(3000);
        }

        log.info("Payment processed successfully");

        return ResponseEntity.ok("Payment Processed Successfully");
    }
}
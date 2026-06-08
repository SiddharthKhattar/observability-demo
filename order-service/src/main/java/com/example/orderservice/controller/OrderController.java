package com.example.orderservice.controller;

import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


@RestController
@RequestMapping("/order")
public class OrderController {

    private final RestTemplate restTemplate;

    private static final Logger log =
            LoggerFactory.getLogger(OrderController.class);

    public OrderController(RestTemplateBuilder builder) {
        this.restTemplate = builder.build();
    }

    @GetMapping("/create")
    public ResponseEntity<String> createOrder() {

        System.out.println("ORDER CONTROLLER HIT");
        log.info("Order creation request received");

        log.info("Order creation request received");

        String paymentUrl =
                "http://payment-service.apps.svc.cluster.local:8080/payment/process";

        try {
            log.info("Calling payment service");

            ResponseEntity<String> response =
                    restTemplate.getForEntity(paymentUrl, String.class);

            log.info("Order created successfully");

            return ResponseEntity.ok(
                    "Order Created -> " + response.getBody());
        } catch (Exception e) {

            log.error("Order creation failed", e);

            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Order Failed -> " + e.getMessage());
        }
    }
}
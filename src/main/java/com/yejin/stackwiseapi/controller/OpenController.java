package com.yejin.stackwiseapi.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class OpenController {

    @GetMapping("/")
    public String hello(){
        return "hello world";
    }

    @GetMapping("/health")
    public String health(){
        return "OK";
    }
}

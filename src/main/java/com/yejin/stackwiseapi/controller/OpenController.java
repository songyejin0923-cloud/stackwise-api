package com.yejin.stackwiseapi.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.*;

@RestController
public class OpenController {

    @GetMapping("/")
    public String hello(){
        return "hello world";
    }

    @GetMapping("/param")
    public String param(
        @RequestParam String name,
        @RequestParam(defaultValue = "40") Integer age
    ) {
//        return "hello "+age+ "살 먹은 " + name + "님";
        return "hello %d살 드신 %s님".formatted(age, name);
    }


    @GetMapping("/health")
    public String health(){
        return "OK";
    }
}

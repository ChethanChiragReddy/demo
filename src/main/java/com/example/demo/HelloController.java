package com.example.demo;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class HelloController {

    public record Item(String name) {}

    private final List<Item> items = new CopyOnWriteArrayList<>();

    @GetMapping("/hello")
    public String hello(@RequestParam(defaultValue = "World") String name) {
        return "Hello, " + name + "!";
    }

    @GetMapping("/items")
    public List<Item> list() {
        return items;
    }

    @PostMapping("/items")
    @ResponseStatus(HttpStatus.CREATED)
    public Item add(@RequestBody Item item) {
        items.add(item);
        return item;
    }
}

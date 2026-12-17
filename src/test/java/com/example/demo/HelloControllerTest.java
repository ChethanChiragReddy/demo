package com.example.demo;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(value = HelloController.class, properties = {
        "app.rate-limit.max-requests=2",
        "app.rate-limit.window-ms=60000"
})
@Import(RateLimitFilter.class)
class HelloControllerTest {

    @Autowired
    MockMvc mvc;

    @Test
    void helloReturnsGreeting() throws Exception {
        mvc.perform(get("/api/hello").with(request -> {
            request.setRemoteAddr("192.0.2.1");
            return request;
        }))
           .andExpect(status().isOk())
           .andExpect(content().string("Hello, World!"));
    }

    @Test
    void rateLimitIsSharedAcrossEndpointsForEachClient() throws Exception {
        mvc.perform(get("/api/hello").with(request -> {
            request.setRemoteAddr("192.0.2.10");
            return request;
        })).andExpect(status().isOk());

        mvc.perform(get("/api/items").with(request -> {
            request.setRemoteAddr("192.0.2.10");
            return request;
        })).andExpect(status().isOk());

        mvc.perform(post("/api/items")
                .contentType("application/json")
                .content("{\"name\":\"pen\"}")
                .with(request -> {
                    request.setRemoteAddr("192.0.2.10");
                    return request;
                }))
            .andExpect(status().isTooManyRequests())
            .andExpect(header().exists("Retry-After"));
    }

    @Test
    void rateLimitIsIndependentBetweenClients() throws Exception {
        mvc.perform(get("/api/hello").with(request -> {
            request.setRemoteAddr("192.0.2.20");
            return request;
        })).andExpect(status().isOk());

        mvc.perform(get("/api/hello").with(request -> {
            request.setRemoteAddr("192.0.2.21");
            return request;
        })).andExpect(status().isOk());
    }
}

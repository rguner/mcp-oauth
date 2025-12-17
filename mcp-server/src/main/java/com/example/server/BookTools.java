package com.example.server;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class BookTools {

    @Tool(description = "Get the list of available books in the library")
    public List<String> getBooks() {
        return List.of(
                "The Great Gatsby",
                "1984",
                "To Kill a Mockingbird",
                "Pride and Prejudice",
                "The Catcher in the Rye");
    }
}

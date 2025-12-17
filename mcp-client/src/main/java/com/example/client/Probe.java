package com.example.client;

import io.modelcontextprotocol.client.transport.HttpClientSseClientTransport;
import java.lang.reflect.Method;

public class Probe {
    public static void main(String[] args) {
        System.out.println("Probing HttpClientSseClientTransport.Builder methods:");
        for (Method m : HttpClientSseClientTransport.Builder.class.getMethods()) {
            System.out.println(m.getName() + " -> " + m.getParameterTypes()[0].getName());
        }
    }
}

package com.tala.miniapi;

import com.sun.net.httpserver.HttpServer;
import com.tala.miniapi.controller.CourseHandler;

import java.net.InetSocketAddress;
import java.util.concurrent.Executors;

public class App {

    public static void main(String[] args) throws Exception {

        HttpServer server = HttpServer.create(
                new InetSocketAddress(8080), 0
        );

        server.createContext(
                "/api/v1/courses",
                new CourseHandler()
        );

        var executor = Executors.newFixedThreadPool(10);
        server.setExecutor(executor);

        Runtime.getRuntime().addShutdownHook(
                new Thread(() -> {
                    server.stop(0);
                    executor.shutdown();
                    System.out.println("Server stopped.");
                })
        );

        server.start();

        System.out.println(
                "Course API running at http://localhost:8080"
        );
    }
}

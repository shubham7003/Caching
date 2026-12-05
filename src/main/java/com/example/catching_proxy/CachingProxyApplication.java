package com.example.catching_proxy;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.nio.file.Path;

@SpringBootApplication
public class CachingProxyApplication {

    public static void main(String[] args) throws Exception {
        Integer port = null;
        String origin = null;
        boolean clear = false;

        try {
            for (int i = 0; i < args.length; i++) {
                switch (args[i]) {
                    case "--port" -> port = Integer.parseInt(args[++i]);
                    case "--origin" -> origin = args[++i];
                    case "--clear-cache" -> clear = true;
                    default -> { usage(); return; }
                }
            }
        } catch (RuntimeException e) {
            usage();
            return;
        }

        Path cacheDir = Path.of(System.getProperty("user.home"), ".caching-proxy");

        if (clear) {
            int removed = new CacheService(cacheDir.toString()).clear();
            System.out.println("Cache cleared (" + removed + " entries removed).");
            return;
        }

        if (port == null || origin == null) {
            usage();
            return;
        }

        System.setProperty("server.port", String.valueOf(port));
        System.setProperty("proxy.origin", origin);

        SpringApplication.run(CachingProxyApplication.class);
        System.out.println("Caching proxy listening on port " + port + " -> " + origin);
    }

    private static void usage() {
        System.out.println("""
                Usage:
                  caching-proxy --port <number> --origin <url>
                  caching-proxy --clear-cache""");
    }
}
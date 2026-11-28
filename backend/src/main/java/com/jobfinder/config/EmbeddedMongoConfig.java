package com.jobfinder.config;

import java.net.InetSocketAddress;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;

import de.bwaldvogel.mongo.MongoServer;
import de.bwaldvogel.mongo.backend.h2.H2Backend;
import de.bwaldvogel.mongo.backend.memory.MemoryBackend;

/**
 * "embedded" profile: runs a small MongoDB-compatible server inside the app (mongo-java-server), so the
 * project can be demoed without installing MongoDB. With app.embedded.file set, data is kept in that
 * H2 file between restarts; when it is blank, everything is in memory (used by the tests).
 * The "mongo" profile skips this and connects to a real MongoDB through MONGODB_URI.
 */
@Configuration
@Profile("embedded")
public class EmbeddedMongoConfig {

    private static final Logger log = LoggerFactory.getLogger(EmbeddedMongoConfig.class);

    @Bean(destroyMethod = "shutdown")
    public MongoServer mongoServer(@Value("${app.embedded.file:}") String file) throws java.io.IOException {
        if (file != null && !file.isBlank()) {
            // H2 does not create missing folders: make data/ (or the folder of EMBEDDED_DB_FILE) on first start
            java.nio.file.Path parent = java.nio.file.Path.of(file).toAbsolutePath().getParent();
            if (parent != null) {
                java.nio.file.Files.createDirectories(parent);
            }
        }
        MongoServer server = file == null || file.isBlank()
                ? new MongoServer(new MemoryBackend())
                : new MongoServer(new H2Backend(file));
        server.bind("127.0.0.1", 0);
        InetSocketAddress address = server.getLocalAddress();
        log.info("Embedded MongoDB-compatible server on {} ({})", address,
                file == null || file.isBlank() ? "in memory" : "file " + file);
        return server;
    }

    @Bean(destroyMethod = "close")
    public MongoClient mongoClient(MongoServer server) {
        InetSocketAddress a = server.getLocalAddress();
        return MongoClients.create("mongodb://" + a.getHostString() + ":" + a.getPort());
    }
}

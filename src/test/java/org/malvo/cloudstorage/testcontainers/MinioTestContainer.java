package org.malvo.cloudstorage.testcontainers;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.DynamicPropertyRegistrar;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.utility.DockerImageName;


@TestConfiguration(proxyBeanMethods = false)
public class MinioTestContainer {
    private final String username = "test";
    private final String password = "12345678";
    private final int port = 9000;
    private final String bucket = "user-files";
    @Bean
    GenericContainer<?> minioContainer() {
        return new GenericContainer(DockerImageName.parse("pgsty/minio:RELEASE.2026-06-18T00-00-00Z"))
                .withEnv("MINIO_ACCESS_KEY", username)
                .withEnv("MINIO_SECRET_KEY", password)
                .withCommand("server", "/data")
                .withExposedPorts(port);
    }

    @Bean
    DynamicPropertyRegistrar minioPropertySource(GenericContainer<?> minioContainer){
        return registry ->{
            registry.add("minio.url", () -> "http://localhost:" + minioContainer.getMappedPort(port));
            registry.add("minio.username", () -> username);
            registry.add("minio.password", () -> password);
            registry.add("minio.bucket", () -> bucket);
        };
    }
}

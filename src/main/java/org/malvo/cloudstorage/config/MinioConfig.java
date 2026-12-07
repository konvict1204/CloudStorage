package org.malvo.cloudstorage.config;

import io.minio.BucketExistsArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.errors.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MinioConfig {

    @Bean
    public MinioClient minioClient(@Value("${minio.url}") String url,
                                   @Value("${minio.username}") String username,
                                   @Value("${minio.password}") String password,
                                   @Value("${minio.bucket}") String bucket) throws Exception {
        MinioClient client = MinioClient.builder()
                .endpoint(url)
                .credentials(username, password)
                .build();

        if(!client.bucketExists(BucketExistsArgs.builder().bucket(bucket).build())){
            client.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
        }

        return client;
    }

}

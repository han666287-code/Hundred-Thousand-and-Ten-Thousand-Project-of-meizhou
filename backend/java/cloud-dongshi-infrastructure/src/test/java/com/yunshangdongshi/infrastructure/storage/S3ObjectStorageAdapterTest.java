package com.yunshangdongshi.infrastructure.storage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.CreateBucketRequest;
import software.amazon.awssdk.services.s3.model.DeleteBucketRequest;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@EnabledIfEnvironmentVariable(named = "MINIO_TEST_ENDPOINT", matches = ".+")
class S3ObjectStorageAdapterTest {
    @Test
    void uploadsReadsAndSignsDownload() throws Exception {
        URI endpoint = URI.create(System.getenv("MINIO_TEST_ENDPOINT"));
        String accessKey = System.getenv("MINIO_TEST_ACCESS_KEY");
        String secretKey = System.getenv("MINIO_TEST_SECRET_KEY");
        String bucket = "p2-" + UUID.randomUUID().toString().substring(0, 8);
        StaticCredentialsProvider credentials = StaticCredentialsProvider.create(
                AwsBasicCredentials.create(accessKey, secretKey)
        );
        S3Configuration configuration = S3Configuration.builder().pathStyleAccessEnabled(true).build();

        try (S3Client client = S3Client.builder()
                .endpointOverride(endpoint)
                .region(Region.US_EAST_1)
                .credentialsProvider(credentials)
                .serviceConfiguration(configuration)
                .build();
             S3Presigner presigner = S3Presigner.builder()
                     .endpointOverride(endpoint)
                     .region(Region.US_EAST_1)
                     .credentialsProvider(credentials)
                     .serviceConfiguration(configuration)
                     .build()) {
            client.createBucket(CreateBucketRequest.builder().bucket(bucket).build());
            S3ObjectStorageAdapter adapter = new S3ObjectStorageAdapter(bucket, client, presigner);
            String objectKey = "p2/test.txt";
            URI uploadUrl = adapter.createUploadUrl(objectKey, "text/plain", Duration.ofMinutes(5));

            HttpRequest upload = HttpRequest.newBuilder(uploadUrl)
                    .header("Content-Type", "text/plain")
                    .PUT(HttpRequest.BodyPublishers.ofString("hello-minio", StandardCharsets.UTF_8))
                    .build();
            var response = HttpClient.newHttpClient().send(
                    upload, HttpResponse.BodyHandlers.discarding()
            );
            assertEquals(200, response.statusCode());

            ObjectStoragePort.StoredObject stored = adapter.read(objectKey);
            assertEquals("hello-minio", new String(stored.content(), StandardCharsets.UTF_8));
            URI downloadUrl = adapter.createDownloadUrl(objectKey, Duration.ofMinutes(5));
            var downloaded = HttpClient.newHttpClient().send(
                    HttpRequest.newBuilder(downloadUrl).GET().build(),
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
            );
            assertTrue(downloaded.body().contains("hello-minio"));

            client.deleteObject(DeleteObjectRequest.builder().bucket(bucket).key(objectKey).build());
            client.deleteBucket(DeleteBucketRequest.builder().bucket(bucket).build());
        }
    }
}

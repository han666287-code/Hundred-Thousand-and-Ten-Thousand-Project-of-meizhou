package com.yunshangdongshi.infrastructure.storage;

import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.CreateBucketRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.HeadBucketRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;

import java.net.URI;
import java.time.Duration;

public class S3ObjectStorageAdapter implements ObjectStoragePort {
    private final String bucket;
    private final S3Client client;
    private final S3Presigner presigner;
    private final boolean ensureBucket;

    public S3ObjectStorageAdapter(String bucket, S3Client client, S3Presigner presigner) {
        this(bucket, client, presigner, false);
    }

    public S3ObjectStorageAdapter(
            String bucket,
            S3Client client,
            S3Presigner presigner,
            boolean ensureBucket
    ) {
        this.bucket = bucket;
        this.client = client;
        this.presigner = presigner;
        this.ensureBucket = ensureBucket;
    }

    @Override
    public URI createUploadUrl(String objectKey, String contentType, Duration ttl) {
        ensureBucketExists();
        PutObjectRequest put = PutObjectRequest.builder()
                .bucket(bucket)
                .key(objectKey)
                .contentType(contentType)
                .build();
        PutObjectPresignRequest request = PutObjectPresignRequest.builder()
                .signatureDuration(ttl)
                .putObjectRequest(put)
                .build();
        return URI.create(presigner.presignPutObject(request).url().toString());
    }

    @Override
    public StoredObject read(String objectKey) {
        ensureBucketExists();
        GetObjectRequest request = GetObjectRequest.builder()
                .bucket(bucket)
                .key(objectKey)
                .build();
        ResponseBytes<GetObjectResponse> bytes = client.getObjectAsBytes(request);
        return new StoredObject(bytes.asByteArray(), bytes.response().contentType());
    }

    @Override
    public URI createDownloadUrl(String objectKey, Duration ttl) {
        ensureBucketExists();
        GetObjectRequest get = GetObjectRequest.builder()
                .bucket(bucket)
                .key(objectKey)
                .build();
        GetObjectPresignRequest request = GetObjectPresignRequest.builder()
                .signatureDuration(ttl)
                .getObjectRequest(get)
                .build();
        return URI.create(presigner.presignGetObject(request).url().toString());
    }

    private void ensureBucketExists() {
        if (!ensureBucket) {
            return;
        }
        try {
            client.headBucket(HeadBucketRequest.builder().bucket(bucket).build());
        } catch (S3Exception exception) {
            if (exception.statusCode() != 404) {
                throw exception;
            }
            try {
                client.createBucket(CreateBucketRequest.builder().bucket(bucket).build());
            } catch (S3Exception createException) {
                if (createException.statusCode() != 409) {
                    throw createException;
                }
            }
        }
    }
}

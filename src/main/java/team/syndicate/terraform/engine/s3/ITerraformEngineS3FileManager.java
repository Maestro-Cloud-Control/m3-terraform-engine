package team.syndicate.terraform.engine.s3;

import java.io.File;
import java.io.InputStream;

public interface ITerraformEngineS3FileManager {

    void uploadFile(String bucketName, String key, byte[] fileContent);

    void uploadFile(String bucketName, String key, InputStream inputStream, long size);

    void uploadFile(String bucketName, String key, String fileContent);

    void uploadDirectory(String bucketName, String key, File directory);

    void downloadDirectory(String bucketName, String key, File targetDirectory);

    byte[] getFileContent(String bucketName, String key);

    void copyFile(String sourceBucket, String sourceKey, String destinationBucket, String destinationKey);

    void copyDirectoryContent(String sourceBucket, String sourceKey,
                              String destinationBucket, String destinationKey);

    void deleteDirectory(String bucketName, String key);
}

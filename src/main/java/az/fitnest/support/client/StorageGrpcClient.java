package az.fitnest.support.client;

import az.fitnest.storage.grpc.DownloadFileRequest;
import az.fitnest.storage.grpc.FileMetadata;
import az.fitnest.storage.grpc.StorageServiceGrpc;
import az.fitnest.storage.grpc.UploadFileRequest;
import az.fitnest.storage.grpc.UploadFileResponse;
import com.google.protobuf.ByteString;
import io.grpc.stub.StreamObserver;
import net.devh.boot.grpc.client.inject.GrpcClient;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.OutputStream;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/** Pictures in the storage service. */
@Component
public class StorageGrpcClient {

    private static final int CHUNK_BYTES = 64 * 1024;
    private static final long DEADLINE_SECONDS = 60;

    @GrpcClient("storage-backend")
    private StorageServiceGrpc.StorageServiceStub asyncStub;

    @GrpcClient("storage-backend")
    private StorageServiceGrpc.StorageServiceBlockingStub blockingStub;

    /** Returns the number of the new file. */
    public String upload(byte[] file, String directory, String filename, String contentType) {
        CompletableFuture<UploadFileResponse> answer = new CompletableFuture<>();
        StreamObserver<UploadFileRequest> request = asyncStub
                .withDeadlineAfter(DEADLINE_SECONDS, TimeUnit.SECONDS)
                .uploadFile(new StreamObserver<>() {
                    @Override
                    public void onNext(UploadFileResponse response) {
                        answer.complete(response);
                    }

                    @Override
                    public void onError(Throwable error) {
                        answer.completeExceptionally(error);
                    }

                    @Override
                    public void onCompleted() {
                        answer.completeExceptionally(new IllegalStateException("Storage sent no answer"));
                    }
                });
        request.onNext(UploadFileRequest.newBuilder().setMetadata(FileMetadata.newBuilder()
                .setDirectory(directory).setFilename(filename).setContentType(contentType)).build());
        for (int start = 0; start < file.length; start += CHUNK_BYTES) {
            request.onNext(UploadFileRequest.newBuilder()
                    .setChunkData(ByteString.copyFrom(file, start, Math.min(CHUNK_BYTES, file.length - start)))
                    .build());
        }
        request.onCompleted();

        UploadFileResponse response = answer.join();
        if (!response.getSuccess() || response.getData().getFsId() <= 0) {
            throw new IllegalStateException("Storage refused the file: " + response.getMessage());
        }
        return Long.toString(response.getData().getFsId());
    }

    public void download(String fileId, OutputStream output) throws IOException {
        var parts = blockingStub.withDeadlineAfter(DEADLINE_SECONDS, TimeUnit.SECONDS)
                .downloadFile(DownloadFileRequest.newBuilder().setFileId(fileId).build());
        while (parts.hasNext()) {
            parts.next().getFileData().writeTo(output);
        }
    }
}

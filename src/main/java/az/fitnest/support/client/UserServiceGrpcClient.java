package az.fitnest.support.client;

 import az.fitnest.user.grpc.UserServiceGrpc;
 import az.fitnest.user.grpc.GetUserByIdRequest;
 import az.fitnest.user.grpc.UserResponse;
 import net.devh.boot.grpc.client.inject.GrpcClient;
 import org.springframework.stereotype.Component;

 import java.util.concurrent.TimeUnit;

 @Component
 public class UserServiceGrpcClient {
     @GrpcClient("user-backend")
     private UserServiceGrpc.UserServiceBlockingStub userServiceStub;

     public UserResponse getUserById(Long userId) {
         GetUserByIdRequest request = GetUserByIdRequest.newBuilder().setUserId(userId).build();
         return userServiceStub.getUserById(request);
     }

     /** For optional lookups on request paths: gives up quickly instead of holding the request. */
     public String getUserLanguage(Long userId) {
         GetUserByIdRequest request = GetUserByIdRequest.newBuilder().setUserId(userId).build();
         return userServiceStub.withDeadlineAfter(500, TimeUnit.MILLISECONDS).getUserById(request).getLanguage();
     }
 }

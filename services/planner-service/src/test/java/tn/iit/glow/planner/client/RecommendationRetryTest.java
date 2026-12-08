package tn.iit.glow.planner.client;
import io.grpc.*;
import io.grpc.stub.StreamObserver;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import tn.iit.glow.planner.api.PlanTypes.Occasion;
import tn.iit.glow.recommendation.grpc.*;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.jupiter.api.Assertions.*;
class RecommendationRetryTest {
 @Test void retryTransientFailureThenRecover() throws Exception {
   AtomicInteger calls=new AtomicInteger();
   Server server=ServerBuilder.forPort(0).addService(new RecommendationServiceGrpc.RecommendationServiceImplBase(){
     @Override public void rankProducts(RankRequest r,StreamObserver<RankResponse> out){
       if(calls.incrementAndGet()<3)out.onError(Status.UNAVAILABLE.asRuntimeException());
       else{out.onNext(RankResponse.newBuilder().addRecommendations(Recommendation.newBuilder().setProductId("1").build()).build());out.onCompleted();}
     }
   }).build().start();
   ManagedChannel channel=ManagedChannelBuilder.forAddress("127.0.0.1",server.getPort()).usePlaintext().build();
   try {
     RecommendationClient client=new RecommendationClient();
     ReflectionTestUtils.setField(client,"stub",RecommendationServiceGrpc.newBlockingStub(channel));
     ReflectionTestUtils.setField(client,"deadline",Duration.ofSeconds(2));
     assertEquals("1",client.rank("casual",List.of(),Occasion.DAILY,BigDecimal.TEN).get(0).getProductId());
     assertEquals(3,calls.get());
   } finally {channel.shutdownNow().awaitTermination(5,TimeUnit.SECONDS);server.shutdownNow().awaitTermination(5,TimeUnit.SECONDS);}
 }
}

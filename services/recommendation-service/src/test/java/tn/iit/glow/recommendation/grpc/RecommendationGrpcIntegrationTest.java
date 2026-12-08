package tn.iit.glow.recommendation.grpc;
import io.grpc.*;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import tn.iit.glow.recommendation.service.RecommendationEngine;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class RecommendationGrpcIntegrationTest {
 @Test void unaryStreamingAndStatus() throws Exception {
   var engine=mock(RecommendationEngine.class);
   var criteria=Criteria.newBuilder().setStyle("casual").build();
   var item=Recommendation.newBuilder().setProductId("1").setName("Hijab").setRank(1).build();
   when(engine.recommend(criteria,1)).thenReturn(List.of(item));
   Server server=ServerBuilder.forPort(0).addService(new RecommendationGrpcService(engine)).build().start();
   ManagedChannel channel=ManagedChannelBuilder.forAddress("127.0.0.1",server.getPort()).usePlaintext().build();
   try {
     var stub=RecommendationServiceGrpc.newBlockingStub(channel).withDeadlineAfter(5,TimeUnit.SECONDS);
     var request=RankRequest.newBuilder().setCriteria(criteria).setLimit(1).build();
     assertEquals(item,stub.rankProducts(request).getRecommendations(0));
     var stream=stub.withDeadlineAfter(5,TimeUnit.SECONDS).streamRecommendations(request);
     assertTrue(stream.hasNext()); assertEquals(item,stream.next()); assertFalse(stream.hasNext());
     var ex=assertThrows(StatusRuntimeException.class,()->stub.rankProducts(RankRequest.getDefaultInstance()));
     assertEquals(Status.Code.INVALID_ARGUMENT,ex.getStatus().getCode());
   } finally {channel.shutdownNow().awaitTermination(5,TimeUnit.SECONDS);server.shutdownNow().awaitTermination(5,TimeUnit.SECONDS);}
 }
}

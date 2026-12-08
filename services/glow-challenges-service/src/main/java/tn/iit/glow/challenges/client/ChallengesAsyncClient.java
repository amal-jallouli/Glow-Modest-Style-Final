package tn.iit.glow.challenges.client;

import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.stub.StreamObserver;
import tn.iit.glow.challenges.grpc.*;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/** Exemple autonome de client gRPC asynchrone (stub) pour le classement. */
public class ChallengesAsyncClient {
 public static void main(String[] args) throws Exception {
  ManagedChannel channel=ManagedChannelBuilder.forAddress("localhost",9094).usePlaintext().build();
  CountDownLatch done=new CountDownLatch(1);
  long start=System.nanoTime();
  GlowChallengesServiceGrpc.newStub(channel).withDeadlineAfter(30, TimeUnit.SECONDS).streamLeaderboard(
   LeaderboardRequest.newBuilder().setLimit(10).build(),
   new StreamObserver<LeaderboardEntry>() {
    public void onNext(LeaderboardEntry e) {
     double elapsed=(System.nanoTime()-start)/1_000_000.0;
     System.out.printf("#%d %s : %d points (reçu après %.2f ms)%n",e.getRank(),e.getDisplayName(),e.getPoints(),elapsed);
    }
    public void onError(Throwable t){t.printStackTrace();done.countDown();}
    public void onCompleted(){System.out.println("Classement terminé");done.countDown();}
   });
  done.await(30,TimeUnit.SECONDS); channel.shutdown();
 }
}

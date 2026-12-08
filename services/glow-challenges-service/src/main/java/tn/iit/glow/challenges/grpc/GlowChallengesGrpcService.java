package tn.iit.glow.challenges.grpc;

import io.grpc.Status;
import jakarta.annotation.PreDestroy;
import io.grpc.stub.StreamObserver;
import net.devh.boot.grpc.server.service.GrpcService;
import tn.iit.glow.challenges.service.ChallengeService;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@GrpcService
public class GlowChallengesGrpcService extends GlowChallengesServiceGrpc.GlowChallengesServiceImplBase {
 private final ChallengeService service;
 private final ExecutorService streamExecutor=Executors.newFixedThreadPool(2);
 public GlowChallengesGrpcService(ChallengeService service){this.service=service;}

 @PreDestroy
 public void shutdown(){ streamExecutor.shutdown(); }

 @Override public void listActiveChallenges(ListChallengesRequest req,StreamObserver<ListChallengesResponse> out){
  try { out.onNext(ListChallengesResponse.newBuilder().addAllChallenges(service.activeChallenges(req.getUserId())).build()); out.onCompleted(); }
  catch(Exception e){out.onError(Status.INTERNAL.withDescription(e.getMessage()).asRuntimeException());}
 }
 @Override public void joinChallenge(JoinChallengeRequest req,StreamObserver<ParticipationResponse> out){
  try{out.onNext(service.join(req.getUserId(),req.getChallengeId()));out.onCompleted();}
  catch(IllegalArgumentException e){out.onError(Status.INVALID_ARGUMENT.withDescription(e.getMessage()).asRuntimeException());}
  catch(Exception e){out.onError(Status.INTERNAL.withDescription("Erreur lors de l'inscription").asRuntimeException());}
 }
 @Override public void submitProgress(SubmitProgressRequest req,StreamObserver<ParticipationResponse> out){
  try{out.onNext(service.submit(req.getUserId(),req.getChallengeId(),req.getProgressIncrement(),req.getProofNote(),req.getPhotosList()));out.onCompleted();}
  catch(IllegalArgumentException e){out.onError(Status.INVALID_ARGUMENT.withDescription(e.getMessage()).asRuntimeException());}
  catch(Exception e){out.onError(Status.INTERNAL.withDescription("Erreur lors de la progression").asRuntimeException());}
 }
 @Override public void listParticipationPhotos(ListParticipationPhotosRequest req, StreamObserver<ListParticipationPhotosResponse> out) {
  try { out.onNext(ListParticipationPhotosResponse.newBuilder().addAllPhotos(service.listPhotos(req.getUserId(), req.getChallengeId())).build()); out.onCompleted(); }
  catch (IllegalArgumentException e) { out.onError(Status.INVALID_ARGUMENT.withDescription(e.getMessage()).asRuntimeException()); }
  catch (Exception e) { out.onError(Status.INTERNAL.withDescription("Impossible de récupérer les photos").asRuntimeException()); }
 }
 @Override public void getParticipationPhoto(GetParticipationPhotoRequest req, StreamObserver<ParticipationPhotoData> out) {
  try { out.onNext(service.getPhoto(req.getUserId(), req.getChallengeId(), req.getPhotoId())); out.onCompleted(); }
  catch (IllegalArgumentException e) { out.onError(Status.NOT_FOUND.withDescription(e.getMessage()).asRuntimeException()); }
  catch (Exception e) { out.onError(Status.INTERNAL.withDescription("Impossible de récupérer la photo").asRuntimeException()); }
 }
 @Override public void getMyRewards(UserRequest req,StreamObserver<RewardsResponse> out){
  try{out.onNext(service.rewards(req.getUserId()));out.onCompleted();}
  catch(IllegalArgumentException e){out.onError(Status.INVALID_ARGUMENT.withDescription(e.getMessage()).asRuntimeException());}
  catch(Exception e){out.onError(Status.INTERNAL.withDescription("Impossible de récupérer les récompenses").asRuntimeException());}
 }
 @Override public void streamLeaderboard(LeaderboardRequest req,StreamObserver<LeaderboardEntry> out){
  streamExecutor.submit(()->{
   try { for(LeaderboardEntry e:service.leaderboard(req.getLimit())) { if(out instanceof io.grpc.stub.ServerCallStreamObserver<?> s && s.isCancelled()) return; out.onNext(e); Thread.sleep(80); } out.onCompleted(); }
   catch(InterruptedException e){Thread.currentThread().interrupt();out.onError(Status.CANCELLED.asRuntimeException());}
   catch(Exception e){out.onError(Status.INTERNAL.withDescription("Erreur du classement").asRuntimeException());}
  });
 }
}

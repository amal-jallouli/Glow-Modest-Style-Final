package tn.iit.glow.challenges.service;

import com.google.protobuf.ByteString;
import java.util.Locale;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.iit.glow.challenges.grpc.*;
import tn.iit.glow.challenges.api.UserBenefitsResponse;

@Service
public class ChallengeService {
 private static final int MAX_PHOTOS = 1;
 private static final int MAX_PHOTO_SIZE = 8 * 1024 * 1024;
 private static final Set<String> ALLOWED_TYPES = Set.of("image/jpeg", "image/png");
 private final JdbcTemplate jdbc;
 private final GeminiChallengeValidator validator;
 public ChallengeService(JdbcTemplate jdbc, GeminiChallengeValidator validator) { this.jdbc = jdbc; this.validator = validator; }

 public List<Challenge> activeChallenges(String userId) {
  require(userId, "user_id");
  String sql = """
      SELECT c.*, CASE WHEN p.completed=true THEN p.progress ELSE COALESCE((SELECT count(*) FROM participation_photos pp WHERE pp.user_id=p.user_id AND pp.challenge_id=p.challenge_id AND pp.ai_verified=true),0) END AS progress,
             CASE WHEN p.user_id IS NULL THEN false ELSE true END AS joined
      FROM challenges c
      LEFT JOIN participations p
        ON p.challenge_id = c.id AND p.user_id = ?
      WHERE c.active = true
        AND CURRENT_DATE BETWEEN c.start_date AND c.end_date
      ORDER BY c.start_date, c.title
      """;
  return jdbc.query(sql, (rs, n) -> mapChallenge(rs), userId);
 }

 private Challenge mapChallenge(ResultSet rs) throws SQLException {
  return Challenge.newBuilder().setChallengeId(rs.getString("id")).setTitle(rs.getString("title"))
   .setDescription(rs.getString("description")).setCategory(rs.getString("category"))
   .setTarget(rs.getInt("target")).setPointsReward(rs.getInt("points_reward"))
   .setStartDate(rs.getDate("start_date").toString()).setEndDate(rs.getDate("end_date").toString())
   .setBadgeName(rs.getString("badge_name")).setCurrentProgress(rs.getInt("progress"))
   .setJoined(rs.getBoolean("joined")).build();
 }

 @Transactional
 public ParticipationResponse join(String userId, String challengeId) {
  require(userId, "user_id"); require(challengeId, "challenge_id");
  Integer exists=jdbc.queryForObject("SELECT count(*) FROM challenges WHERE id=? AND active=true AND CURRENT_DATE BETWEEN start_date AND end_date", Integer.class, challengeId);
  if(exists==null || exists==0) return response(false,"Challenge introuvable ou expiré",0,false,0,"");
  jdbc.update("INSERT INTO participations(user_id,challenge_id,progress,completed) VALUES(?,?,0,false) ON CONFLICT(user_id,challenge_id) DO NOTHING",userId,challengeId);
  return response(true,"Participation enregistrée",progress(userId,challengeId),false,0,"");
 }

 @Transactional
 public ParticipationResponse submit(String userId, String challengeId, int increment, String note,
                                     List<ChallengePhoto> photos) {
  require(userId,"user_id"); require(challengeId,"challenge_id");
  List<ChallengePhoto> safePhotos = photos == null ? List.of() : photos;
  validatePhotos(safePhotos);
  if(increment!=1 || safePhotos.size()!=1) return response(false,"Une seule photo et une seule étape par soumission sont requises.",0,false,0,"");
  Integer joined=jdbc.queryForObject("SELECT count(*) FROM participations WHERE user_id=? AND challenge_id=?",Integer.class,userId,challengeId);
  if(joined==null || joined==0) return response(false,"Rejoins le challenge avant de soumettre ta progression",0,false,0,"");
  var rows=jdbc.query("SELECT c.target,c.points_reward,c.badge_name,p.progress,p.completed FROM challenges c JOIN participations p ON p.challenge_id=c.id WHERE p.user_id=? AND c.id=? AND c.active=true AND CURRENT_DATE BETWEEN c.start_date AND c.end_date FOR UPDATE OF p",(rs,n)->new Object[]{rs.getInt(1),rs.getInt(2),rs.getString(3),rs.getInt(4),rs.getBoolean(5)},userId,challengeId);
  if(rows.isEmpty()) return response(false,"Challenge indisponible",0,false,0,"");
  Object[] r=rows.get(0); int target=(int)r[0], reward=(int)r[1], old=(int)r[3]; boolean done=(boolean)r[4];
  if(done) return response(true,"Challenge déjà terminé",old,true,0,"");
  List<ChallengePhoto> verified = jdbc.query("""
      SELECT file_name,content_type,photo_data FROM participation_photos
      WHERE user_id=? AND challenge_id=? AND ai_verified=true ORDER BY photo_id
      """, (rs,n)->ChallengePhoto.newBuilder().setFileName(rs.getString(1))
      .setContentType(rs.getString(2)).setContent(ByteString.copyFrom(rs.getBytes(3))).build(),userId,challengeId);
  int verifiedCount=verified.size();
  var verdict=validator.validate(userId,challengeId,safePhotos.get(0),verified,note);
  if(!verdict.accepted()) return response(false,verdict.message(),verifiedCount,false,0,"");
  if(io.grpc.Context.current().isCancelled()) return response(false,"Analyse interrompue. Réessaie.",verifiedCount,false,0,"");
  int next=Math.min(target,verifiedCount+1); boolean completed=next>=target;
  jdbc.update("UPDATE participations SET progress=?,completed=?,proof_note=?,updated_at=CURRENT_TIMESTAMP WHERE user_id=? AND challenge_id=?",next,completed,note==null?"":note,userId,challengeId);
  for (ChallengePhoto photo : safePhotos) {
   byte[] data = photo.getContent().toByteArray();
   String safeName = safeFileName(photo.getFileName());
   jdbc.update("""
       INSERT INTO participation_photos(user_id,challenge_id,file_name,content_type,file_size,photo_data,ai_verified)
       VALUES(?,?,?,?,?,?,true)
       """, userId, challengeId, safeName, photo.getContentType(), data.length, data);
  }
  int awarded=0; String badge="";
  if(completed) {
   awarded=reward; badge=(String)r[2];
   jdbc.update("INSERT INTO user_rewards(user_id,points) VALUES(?,?) ON CONFLICT(user_id) DO UPDATE SET points=user_rewards.points+EXCLUDED.points",userId,awarded);
   if(badge!=null && !badge.isBlank()) jdbc.update("INSERT INTO user_badges(user_id,badge_name) VALUES(?,?) ON CONFLICT DO NOTHING",userId,badge);
   // The basket coupon is derived from this persisted completed participation.
  }
  return response(true,completed?"Challenge terminé ! Récompense créditée":"Photo validée par Gemini : "+verdict.message(),next,completed,awarded,badge==null?"":badge);
 }

 private void validatePhotos(List<ChallengePhoto> photos) {
  if (photos == null) return;
  if (photos.size() > MAX_PHOTOS) throw new IllegalArgumentException("Une photo par étape");
  for (ChallengePhoto photo : photos) {
   String type = photo.getContentType().toLowerCase(Locale.ROOT);
   int size = photo.getContent().size();
   if (!ALLOWED_TYPES.contains(type)) throw new IllegalArgumentException("Format photo non accepté");
   if (size <= 0 || size > MAX_PHOTO_SIZE) throw new IllegalArgumentException("Chaque photo doit peser entre 1 octet et 8 Mo");
   if (photo.getFileName().isBlank()) throw new IllegalArgumentException("Nom de fichier photo manquant");
  }
 }

 public List<ParticipationPhotoMetadata> listPhotos(String userId, String challengeId) {
  require(userId, "user_id"); require(challengeId, "challenge_id");
  return jdbc.query("""
      SELECT photo_id,file_name,content_type,file_size,created_at
      FROM participation_photos
      WHERE user_id=? AND challenge_id=?
      ORDER BY photo_id DESC
      """, (rs,n) -> ParticipationPhotoMetadata.newBuilder()
          .setPhotoId(rs.getLong("photo_id"))
          .setFileName(rs.getString("file_name"))
          .setContentType(rs.getString("content_type"))
          .setFileSize(rs.getLong("file_size"))
          .setCreatedAt(rs.getTimestamp("created_at").toInstant().toString())
          .build(), userId, challengeId);
 }

 public ParticipationPhotoData getPhoto(String userId, String challengeId, long photoId) {
  require(userId, "user_id"); require(challengeId, "challenge_id");
  List<ParticipationPhotoData> photos = jdbc.query("""
      SELECT file_name,content_type,photo_data
      FROM participation_photos
      WHERE user_id=? AND challenge_id=? AND photo_id=?
      """, (rs,n) -> ParticipationPhotoData.newBuilder()
          .setFileName(rs.getString("file_name"))
          .setContentType(rs.getString("content_type"))
          .setContent(ByteString.copyFrom(rs.getBytes("photo_data")))
          .build(), userId, challengeId, photoId);
  if (photos.isEmpty()) throw new IllegalArgumentException("Photo introuvable pour cette participation");
  return photos.get(0);
 }

 public RewardsResponse rewards(String userId) {
  require(userId,"user_id");
  Integer points=jdbc.queryForObject("SELECT COALESCE((SELECT points FROM user_rewards WHERE user_id=?),0)",Integer.class,userId);
  List<String> badges=jdbc.query("SELECT badge_name FROM user_badges WHERE user_id=? ORDER BY unlocked_at DESC",(rs,n)->rs.getString(1),userId);
  return RewardsResponse.newBuilder().setUserId(userId).setTotalPoints(points==null?0:points).addAllBadges(badges).build();
 }

 /** Derive application privileges only from badges persisted by this service. */
 public UserBenefitsResponse benefits(String userId) {
  require(userId, "user_id");
  // Existing completed participations are also eligible; no duplicate issuance on refresh.
  List<UserBenefitsResponse.BasketCoupon> basketCoupons = jdbc.query("""
      SELECT c.id, c.title FROM participations p JOIN challenges c ON c.id=p.challenge_id
      WHERE p.user_id=? AND p.completed=true ORDER BY p.updated_at DESC, c.id
      """, (rs,n) -> basketCoupon(userId,rs.getString(1),rs.getString(2)), userId)
      .stream().filter(java.util.Objects::nonNull).toList();
  RewardsResponse rewards = rewards(userId);
  Set<String> earned = Set.copyOf(rewards.getBadgesList());
  java.util.ArrayList<String> privileges = new java.util.ArrayList<>();
  if (earned.contains("Beige Icon")) privileges.add("BEIGE_SIGNATURE_THEME");
  if (earned.contains("Creative Stylist")) privileges.add("CREATIVE_STUDIO");
  int badgeCount = earned.size();
  String status = badgeCount >= 3 ? "Muse Glow" : badgeCount == 2 ? "Glow Insider"
      : badgeCount == 1 ? "Membre Glow" : "Exploratrice Glow";
  UserBenefitsResponse.BasketCoupon best = basketCoupons.stream()
      .max(java.util.Comparator.comparingInt(UserBenefitsResponse.BasketCoupon::discountPercent)).orElse(null);
  if (best != null) privileges.add("PARTNER_DISCOUNT");
  List<tn.iit.glow.challenges.api.PromoCouponResponse> promoCoupons = jdbc.query("""
      SELECT coupon_id, challenge_id, coupon_code, product_id, product_name, partner_slug,
             discount_percent, created_at, expires_at
      FROM user_promo_coupons
      WHERE user_id=? AND expires_at > CURRENT_TIMESTAMP
      ORDER BY created_at DESC
      """, (rs, n) -> new tn.iit.glow.challenges.api.PromoCouponResponse(
          rs.getLong("coupon_id"), rs.getString("challenge_id"), rs.getString("coupon_code"),
          rs.getLong("product_id"), rs.getString("product_name"), rs.getString("partner_slug"),
          rs.getInt("discount_percent"), rs.getTimestamp("created_at").toInstant().toString(),
          rs.getTimestamp("expires_at").toInstant().toString()), userId);
  return new UserBenefitsResponse(userId, rewards.getTotalPoints(), rewards.getBadgesList(),
      List.copyOf(privileges), status, best == null ? 0 : best.discountPercent(),
      best == null ? null : best.couponCode(), promoCoupons, basketCoupons);
 }

 /** Stable coupon identity per completed weekly challenge and account. */
 private UserBenefitsResponse.BasketCoupon basketCoupon(String userId, String id, String title) {
  int percent = id.startsWith("beige-week-") ? 10 : id.startsWith("one-hijab-three-looks-") ? 20 : id.startsWith("budget-look-") ? 30 : 0;
  if (percent == 0) return null;
  String suffix = UUID.nameUUIDFromBytes((userId + "|" + id).getBytes(java.nio.charset.StandardCharsets.UTF_8))
      .toString().replace("-", "").toUpperCase(Locale.ROOT).substring(0,24);
  return new UserBenefitsResponse.BasketCoupon(id,title,"GLOW-"+percent+"-"+suffix,percent);
 }

 public List<LeaderboardEntry> leaderboard(int limit) {
  int safeLimit=Math.max(1,Math.min(limit==0?10:limit,100));
  return jdbc.query("SELECT r.user_id,r.points,COALESCE(u.display_name,r.user_id) display_name FROM user_rewards r LEFT JOIN challenge_users u ON u.user_id=r.user_id ORDER BY r.points DESC LIMIT ?",(rs,n)->LeaderboardEntry.newBuilder().setRank(n+1).setUserId(rs.getString("user_id")).setPoints(rs.getInt("points")).setDisplayName(rs.getString("display_name")).build(),safeLimit);
 }
 private int progress(String u,String c){Integer p=jdbc.queryForObject("SELECT CASE WHEN p.completed THEN p.progress ELSE (SELECT count(*) FROM participation_photos pp WHERE pp.user_id=p.user_id AND pp.challenge_id=p.challenge_id AND pp.ai_verified=true) END FROM participations p WHERE p.user_id=? AND p.challenge_id=?",Integer.class,u,c);return p==null?0:p;}
 private ParticipationResponse response(boolean ok,String msg,int progress,boolean done,int points,String badge){return ParticipationResponse.newBuilder().setSuccess(ok).setMessage(msg).setCurrentProgress(progress).setCompleted(done).setPointsAwarded(points).setBadgeUnlocked(badge).build();}
 private void require(String v,String name){if(v==null||v.isBlank())throw new IllegalArgumentException(name+" obligatoire");}
 private String safeFileName(String fileName) {
  String normalized = fileName == null ? "" : fileName.replace('\\', '/');
  String base = normalized.substring(normalized.lastIndexOf('/') + 1);
  String cleaned = base.replaceAll("[^a-zA-Z0-9._ -]", "_").trim();
  return cleaned.isBlank() ? "participation-photo" : cleaned.substring(0, Math.min(cleaned.length(), 255));
 }
}

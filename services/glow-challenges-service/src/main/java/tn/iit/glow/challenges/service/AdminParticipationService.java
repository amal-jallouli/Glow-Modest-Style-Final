package tn.iit.glow.challenges.service;

import java.util.List;
import java.time.LocalDateTime;
import java.time.LocalDate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AdminParticipationService {
    private final JdbcTemplate jdbc;
    public AdminParticipationService(JdbcTemplate jdbc) { this.jdbc = jdbc; }
    public record ParticipationView(String userId, String displayName, String challengeId,
        String title, String category, int progress, int target, boolean completed,
        LocalDate startDate, LocalDate endDate, LocalDateTime updatedAt, long photoCount) {}

    @Transactional(readOnly=true)
    public List<ParticipationView> list() {
        return jdbc.query("""
            SELECT p.user_id, u.display_name, c.id, c.title, c.category, p.progress,
                   c.target, p.completed, c.start_date, c.end_date, p.updated_at,
                   (SELECT count(*) FROM participation_photos f
                    WHERE f.user_id=p.user_id AND f.challenge_id=p.challenge_id) AS photo_count
            FROM participations p JOIN challenges c ON c.id=p.challenge_id
            LEFT JOIN challenge_users u ON u.user_id=p.user_id
            ORDER BY p.updated_at DESC NULLS LAST, p.user_id, c.id
            """, (rs,n) -> new ParticipationView(rs.getString(1),rs.getString(2),rs.getString(3),
                rs.getString(4),rs.getString(5),rs.getInt(6),rs.getInt(7),rs.getBoolean(8),
                rs.getObject(9,LocalDate.class),rs.getObject(10,LocalDate.class),
                rs.getObject(11,LocalDateTime.class),rs.getLong(12)));
    }
    private record Reward(boolean completed, int points, String badge) {}
    @Transactional
    public void delete(String userId, String challengeId) {
        // Lock the same participation row as the progress submission transaction.
        var rows = jdbc.query("""
            SELECT p.completed,c.points_reward,c.badge_name FROM participations p
            JOIN challenges c ON c.id=p.challenge_id
            WHERE p.user_id=? AND p.challenge_id=? FOR UPDATE OF p
            """, (rs,n) -> new Reward(rs.getBoolean(1),rs.getInt(2),rs.getString(3)),userId,challengeId);
        if (rows.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Participation introuvable.");
        Reward reward = rows.get(0);
        jdbc.update("DELETE FROM participation_photos WHERE user_id=? AND challenge_id=?",userId,challengeId);
        jdbc.update("DELETE FROM user_promo_coupons WHERE user_id=? AND challenge_id=?",userId,challengeId);
        jdbc.update("DELETE FROM participations WHERE user_id=? AND challenge_id=?",userId,challengeId);
        if (reward.completed()) {
            jdbc.update("UPDATE user_rewards SET points=GREATEST(0,points-?) WHERE user_id=?",reward.points(),userId);
            if (reward.badge()!=null && !reward.badge().isBlank()) {
                jdbc.update("""
                    DELETE FROM user_badges WHERE user_id=? AND badge_name=? AND NOT EXISTS (
                      SELECT 1 FROM participations p JOIN challenges c ON c.id=p.challenge_id
                      WHERE p.user_id=? AND p.completed=true AND c.badge_name=?)
                    """,userId,reward.badge(),userId,reward.badge());
            }
        }
        // Basket coupons are derived from completed participations: removed automatically.
        // Paid orders and the Partner Store redemption ledger are intentionally untouched.
    }
}

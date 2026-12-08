package tn.iit.glow.challenges.service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.time.DayOfWeek;
import java.time.temporal.WeekFields;
import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class WeeklyChallengeScheduler implements CommandLineRunner {
    private static final ZoneId TUNIS = ZoneId.of("Africa/Tunis");
    private final JdbcTemplate jdbc;

    public WeeklyChallengeScheduler(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @Override
    public void run(String... args) { createCurrentWeekChallenges(); }

    @Scheduled(cron = "0 5 0 * * MON", zone = "Africa/Tunis")
    public void createNextWeekChallenges() { createCurrentWeekChallenges(); }

    private void createCurrentWeekChallenges() {
        LocalDate today = LocalDate.now(TUNIS);
        LocalDate monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate sunday = monday.plusDays(6);
        WeekFields iso = WeekFields.ISO;
        int weekYear = monday.get(iso.weekBasedYear());
        int week = monday.get(iso.weekOfWeekBasedYear());
        String suffix = String.format("%04d-W%02d", weekYear, week);

        insert("beige-week-" + suffix, "Beige Week",
                "Create and save three beige outfits this week.", "STYLE", 3, 100, "Beige Icon", monday, sunday);
        insert("one-hijab-three-looks-" + suffix, "One Hijab, Three Looks",
                "Style one hijab in three different outfits.", "STYLING", 3, 80, "Creative Stylist", monday, sunday);
        insert("budget-look-" + suffix, "Budget Challenge",
                "Create two complete looks within your chosen budget.", "BUDGET", 2, 120, "Smart Shopper", monday, sunday);
    }

    private void insert(String id, String title, String description, String category, int target,
                        int points, String badge, LocalDate start, LocalDate end) {
        jdbc.update("""
                INSERT INTO challenges(id,title,description,category,target,points_reward,start_date,end_date,badge_name,active)
                VALUES (?,?,?,?,?,?,?,?,?,TRUE) ON CONFLICT(id) DO NOTHING
                """, id, title, description, category, target, points, start, end, badge);
    }
}

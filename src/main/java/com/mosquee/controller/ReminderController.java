package com.mosquee.controller;

import com.mosquee.model.SchedulerSnapshot;
import com.mosquee.service.PrayerScheduler;
import com.mosquee.util.AppPaths;
import java.awt.Font;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.temporal.ChronoUnit;
import javax.swing.*;

/** Rappels facon Tawkit, lus dans rappels.txt : 15.BEFORE.FAJR.(message) */
public class ReminderController {
    private final PrayerScheduler scheduler;
    private final JFrame owner;
    private String lastShown = "";

    public ReminderController(PrayerScheduler scheduler, JFrame owner) {
        this.scheduler = scheduler;
        this.owner = owner;
    }

    public void start() {
        new Timer(1000, e -> check()).start();
    }

    private void check() {
        Path file = AppPaths.resolve("rappels.txt");
        if (!Files.exists(file)) return;
        try {
            SchedulerSnapshot s = scheduler.evaluateNow();
            var now = s.currentTime().toLocalTime().truncatedTo(ChronoUnit.MINUTES);
            for (String line : Files.readAllLines(file)) {
                Reminder reminder = Reminder.parse(line).orElse(null);
                if (reminder == null) continue;
                String id = s.currentTime().toLocalDate() + line;
                if (reminder.timeFor(s.todayPrayers()).equals(now) && !id.equals(lastShown)) {
                    lastShown = id;
                    show(reminder.message());
                }
            }
        } catch (Exception ex) {
            System.err.println("rappels.txt illisible : " + ex.getMessage());
        }
    }

    private void show(String text) {
        JLabel label = new JLabel(text, SwingConstants.CENTER);
        label.setFont(label.getFont().deriveFont(Font.BOLD, 32f));
        label.setBorder(BorderFactory.createEmptyBorder(30, 40, 30, 40));
        JDialog dialog = new JDialog(owner, "Rappel");
        dialog.add(label);
        dialog.pack();
        dialog.setLocationRelativeTo(owner);
        dialog.setVisible(true);
        Timer close = new Timer(12_000, e -> dialog.dispose());
        close.setRepeats(false);
        close.start();
    }
}

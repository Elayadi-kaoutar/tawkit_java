package com.mosquee.controller;

import com.mosquee.model.PrayerState;
import com.mosquee.service.MicrophoneService;
import com.mosquee.service.PrayerScheduler;
import javax.swing.SwingUtilities;

/** Declenche l'iqama si le micro entend un son fort pendant le compte a rebours. */
public class IqamaMicController {
    private static final int THRESHOLD = Integer.getInteger("mic.seuil", 25);
    private final PrayerScheduler scheduler;
    private final MicrophoneService mic = new MicrophoneService();
    private final IqamaSoundDetector detector = new IqamaSoundDetector(THRESHOLD);

    public IqamaMicController(PrayerScheduler scheduler) {
        this.scheduler = scheduler;
    }

    public void start() {
        if (!Boolean.getBoolean("mic.actif")) {
            return; // micro desactive par defaut : -Dmic.actif=true pour l'activer
        }
        if (!mic.start(level -> SwingUtilities.invokeLater(() -> onLevel(level)))) {
            System.err.println("Micro indisponible : iqama par minuterie seule.");
        }
    }

    private void onLevel(int level) {
        if (scheduler.evaluateNow().state() != PrayerState.COMPTE_A_REBOURS_IQAMA) {
            detector.reset();
        } else if (detector.onLevel(level, System.currentTimeMillis())) {
            scheduler.triggerIqamaNow();
        }
    }
}
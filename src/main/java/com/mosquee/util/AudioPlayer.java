package com.mosquee.util;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import javax.sound.sampled.LineEvent;
import javax.sound.sampled.SourceDataLine;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * Lecteur audio base uniquement sur javax.sound.sampled (fichiers .wav et bips
 * synthetiques).
 * La lecture est executee dans un thread dedie pour ne jamais bloquer
 * l'interface Swing.
 */
public class AudioPlayer {

    private static final Path SOUNDS_DIR = AppPaths.resolve("sounds");
    private volatile Clip activeClip;
    private volatile boolean iqamaLoopRunning = false;

    /**
     * Liste les fichiers .wav disponibles dans le dossier sounds/.
     */
    public List<String> listAvailableWavFiles() {

        // Path chemin = SOUNDS_DIR.toAbsolutePath();
        // System.out.println("Java cherche ici : " + chemin);
        // System.out.println("Le dossier existe ? : " +
        // java.nio.file.Files.exists(chemin));
        List<String> files = new ArrayList<>();
        if (!Files.isDirectory(SOUNDS_DIR)) {
            return files;
        }
        try (Stream<Path> stream = Files.list(SOUNDS_DIR)) {
            stream.filter(Files::isRegularFile)
                    .map(p -> p.getFileName().toString())
                    .filter(name -> name.toLowerCase().endsWith(".wav"))
                    .sorted()
                    .forEach(files::add);
        } catch (IOException ignored) {
            // Si le dossier est inaccessible, on renvoie une liste vide sans bloquer l'UI.
        }
        return files;
    }

    /**
     * Joue un fichier .wav place dans sounds/ avec le volume donne (0 a 100).
     * Si le fichier n'existe pas encore, joue un signal sonore doux de secours.
     */
    public void playAdhan(String fileName, int volumePercent) {
        stop();
        Thread playerThread = new Thread(() -> {
            Path wavPath = SOUNDS_DIR.resolve(fileName == null ? "" : fileName);
            if (fileName != null && !fileName.isBlank() && Files.isRegularFile(wavPath)) {
                playWavFile(wavPath, volumePercent);
            } else {
                // Evite une erreur silencieuse si l'utilisateur n'a pas encore copie de .wav
                // dans sounds/.
                playToneSequence(new int[] { 523, 659, 784 }, 260, volumePercent);
            }
        }, "mosquee-audio-adhan");
        playerThread.setDaemon(true);
        playerThread.start();
    }

    /**
     * Joue un bip discret avant l'adhan.
     */
    public void playPreAdhanBeep(int volumePercent) {
        Thread beepThread = new Thread(() -> playToneSequence(new int[] { 880, 880 }, 140, volumePercent),
                "mosquee-audio-beep");
        beepThread.setDaemon(true);
        beepThread.start();
    }

    /**
     * Arrete la lecture en cours s'il y en a une.
     */
    public void stop() {
        stopIqamaBeep();
        Clip clip = activeClip;
        if (clip != null) {
            try {
                clip.stop();
                clip.close();
            } catch (Exception ignored) {
                // Fermeture defensive.
            } finally {
                activeClip = null;
            }
        }
    }

    private void playWavFile(Path wavPath, int volumePercent) {
        try (AudioInputStream audioStream = AudioSystem.getAudioInputStream(wavPath.toFile())) {
            Clip clip = AudioSystem.getClip();
            clip.open(audioStream);
            applyVolume(clip, volumePercent);
            activeClip = clip;
            clip.addLineListener(event -> {
                if (event.getType() == LineEvent.Type.STOP) {
                    clip.close();
                    if (activeClip == clip) {
                        activeClip = null;
                    }
                }
            });
            clip.start();
        } catch (Exception ignored) {
            // En cas de format WAV incompatible, on joue le signal de secours.
            playToneSequence(new int[] { 523, 659 }, 220, volumePercent);
        }
    }

    private void applyVolume(Clip clip, int volumePercent) {
        if (!clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
            return;
        }
        FloatControl gain = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
        int clamped = Math.max(0, Math.min(100, volumePercent));
        if (clamped == 0) {
            gain.setValue(gain.getMinimum());
            return;
        }
        // Conversion logarithmique : la perception humaine du volume est en decibels.
        float linear = clamped / 100.0f;
        float dB = (float) (20.0 * Math.log10(linear));
        float safeDb = Math.max(gain.getMinimum(), Math.min(gain.getMaximum(), dB));
        gain.setValue(safeDb);
    }

    private void playToneSequence(int[] frequenciesHz, int noteDurationMs, int volumePercent) {
        int clamped = Math.max(0, Math.min(100, volumePercent));
        if (clamped == 0) {
            return;
        }
        float sampleRate = 22050f;
        AudioFormat format = new AudioFormat(sampleRate, 16, 1, true, false);
        try (SourceDataLine line = AudioSystem.getSourceDataLine(format)) {
            line.open(format);
            line.start();
            double amplitude = (clamped / 100.0) * 0.35;
            for (int freq : frequenciesHz) {
                writeSineNote(line, sampleRate, freq, noteDurationMs, amplitude);
                writeSilence(line, sampleRate, 60);
            }
            line.drain();
        } catch (Exception ignored) {
            // Certains environnements sans carte son (CI / headless) ne possedent pas de
            // ligne audio.
        }
    }

    private void writeSineNote(SourceDataLine line, float sampleRate, int freqHz, int durationMs, double amplitude) {
        int samples = (int) ((durationMs / 1000.0) * sampleRate);
        byte[] buffer = new byte[samples * 2];
        for (int i = 0; i < samples; i++) {
            double angle = 2.0 * Math.PI * i * freqHz / sampleRate;
            // Enveloppe douce en debut/fin pour eviter un claquement audio.
            double envelope = Math.min(1.0, Math.min(i / 200.0, (samples - i) / 200.0));
            short val = (short) (Math.sin(angle) * 32767.0 * amplitude * envelope);
            buffer[2 * i] = (byte) (val & 0xFF);
            buffer[2 * i + 1] = (byte) ((val >> 8) & 0xFF);
        }
        line.write(buffer, 0, buffer.length);
    }

    private void writeSilence(SourceDataLine line, float sampleRate, int durationMs) {
        int samples = (int) ((durationMs / 1000.0) * sampleRate);
        byte[] silence = new byte[samples * 2];
        line.write(silence, 0, silence.length);
    }

    // Joue un bip repetitif pour l'Iqama jusqu'a l'appel de stopIqamaBeep().
    public void startIqamaBeepLoop(int volumePercent) {
        stop(); // Coupe l'adhan s'il joue encore
        iqamaLoopRunning = true;
        System.out.println("[AUDIO] Thread Iqama demarre (volume=" + volumePercent + "%)");
        Thread iqamaThread = new Thread(() -> {
            while (iqamaLoopRunning) {
                playToneSequence(new int[] { 988, 1175 }, 180, volumePercent); // Double bip aigu (Si5 - Ré6)
                System.out.println("[AUDIO] Bip Iqama execute avec succes (volume=" + volumePercent + "%) !");
                try {
                    // Pause de 1,5 seconde entre chaque serie de bips (verifie toutes les 100ms si
                    // arrete)
                    for (int i = 0; i < 15 && iqamaLoopRunning; i++) {
                        Thread.sleep(100);
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
            System.out.println("[AUDIO] Thread Iqama arrete proprement.");
        }, "mosquee-audio-iqama");
        iqamaThread.setDaemon(true);
        iqamaThread.start();
    }

    public void stopIqamaBeep() {
        iqamaLoopRunning = false;
    }
}

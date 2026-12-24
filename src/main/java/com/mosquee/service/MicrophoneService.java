package com.mosquee.service;

import java.util.function.IntConsumer;
import javax.sound.sampled.*;

/** Lit le micro dans un thread et publie un niveau sonore de 0 à 100. */
public class MicrophoneService {
    private volatile boolean running;

    public boolean start(IntConsumer onLevel) {
        try {
            AudioFormat f = new AudioFormat(16000, 16, 1, true, false);
            TargetDataLine line = AudioSystem.getTargetDataLine(f);
            line.open(f);
            line.start();
            running = true;
            Thread t = new Thread(() -> {
                byte[] buf = new byte[3200]; // 100 ms
                while (running) {
                    int n = line.read(buf, 0, buf.length);
                    onLevel.accept(level(buf, n));
                }
                line.close();
            });
            t.setDaemon(true);
            t.start();
            return true;
        } catch (Exception e) {   // pas de micro : la minuterie seule suffit
            return false;
        }
    }
    /** Niveau efficace (0 a 100) d'un bloc PCM 16 bits petit-boutiste. */
    static int level(byte[] pcm, int length) {
        double sum = 0;
        for (int i = 0; i + 1 < length; i += 2) {
            int v = (short) ((pcm[i] & 0xff) | (pcm[i + 1] << 8));
            sum += (double) v * v;
        }
        double rms = Math.sqrt(sum / Math.max(1, length / 2));
        return (int) Math.min(100, rms / 100);
    }

}

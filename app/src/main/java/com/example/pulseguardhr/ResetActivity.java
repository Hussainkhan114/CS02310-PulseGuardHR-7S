package com.example.pulseguardhr;

import android.content.Intent;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import java.util.Locale;
import java.util.Random;

public class ResetActivity extends AppCompatActivity {
    private boolean isRunning = false;
    private CountDownTimer timer;
    private int soundIndex = 0;
    private final String[] sounds = {
            "Calm Piano Melody",
            "Crystal Rain & Chimes",
            "Forest Wind & Harmony",
            "Ocean Waves"
    };
    private Thread audioThread;
    private volatile boolean isPlayingAudio = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_reset);

        TextView btnBack = findViewById(R.id.btnBackReset);
        TextView tvTimerPill = findViewById(R.id.tvResetTimerPill);
        TextView tvPhase = findViewById(R.id.tvBreathingPhase);
        TextView tvSub = findViewById(R.id.tvBreathingSub);
        LinearLayout coreCircle = findViewById(R.id.breathingCoreCircle);
        TextView tvSound = findViewById(R.id.tvAmbientSoundName);
        TextView btnChangeSound = findViewById(R.id.btnChangeSound);
        Button btnBegin = findViewById(R.id.btnBeginReset);

        tvSound.setText(sounds[0]);
        btnBack.setOnClickListener(v -> finish());

        // Clicking "Change" switches track & immediately plays it so user hears the song
        btnChangeSound.setOnClickListener(v -> {
            soundIndex = (soundIndex + 1) % sounds.length;
            tvSound.setText(sounds[soundIndex]);
            Toast.makeText(this, "Playing: " + sounds[soundIndex], Toast.LENGTH_SHORT).show();
            stopAmbientSound();
            startAmbientSound(soundIndex);
        });

        btnBegin.setOnClickListener(v -> {
            if (isRunning) {
                if (timer != null) timer.cancel();
                stopAmbientSound();
                isRunning = false;
                btnBegin.setText("Begin Reset   →");
                tvPhase.setText("Ready?");
                tvSub.setText("Find your pace");
                tvTimerPill.setText("🕒  3:00 min");
                coreCircle.animate().scaleX(1.0f).scaleY(1.0f).setDuration(400).start();
            } else {
                isRunning = true;
                btnBegin.setText("Pause Reset");
                stopAmbientSound();
                startAmbientSound(soundIndex);
                timer = new CountDownTimer(180000, 1000) {
                    @Override
                    public void onTick(long millisUntilFinished) {
                        int totalSec = (int) (millisUntilFinished / 1000);
                        int mins = totalSec / 60;
                        int secs = totalSec % 60;
                        tvTimerPill.setText(String.format(Locale.getDefault(), "🕒  %d:%02d", mins, secs));

                        int cycle = (180 - totalSec) % 8;
                        if (cycle < 4) {
                            tvPhase.setText("Inhale...");
                            tvSub.setText("Expand gently");
                            coreCircle.animate().scaleX(1.12f).scaleY(1.12f).setDuration(900).start();
                        } else {
                            tvPhase.setText("Exhale...");
                            tvSub.setText("Let tension go");
                            coreCircle.animate().scaleX(0.95f).scaleY(0.95f).setDuration(900).start();
                        }
                    }

                    @Override
                    public void onFinish() {
                        isRunning = false;
                        stopAmbientSound();
                        btnBegin.setText("Begin Reset   →");
                        tvPhase.setText("Complete ✓");
                        tvSub.setText("Mind refreshed");
                        tvTimerPill.setText("🕒  3:00 min");
                        coreCircle.animate().scaleX(1.0f).scaleY(1.0f).setDuration(400).start();
                    }
                }.start();
            }
        });

        findViewById(R.id.navHome).setOnClickListener(v -> startActivity(new Intent(this, HomeActivity.class)));
        findViewById(R.id.navPulse).setOnClickListener(v -> startActivity(new Intent(this, CheckInActivity.class)));
        findViewById(R.id.navKudos).setOnClickListener(v -> startActivity(new Intent(this, KudosActivity.class)));
        findViewById(R.id.navCareer).setOnClickListener(v -> startActivity(new Intent(this, CareerActivity.class)));
    }

    private void startAmbientSound(int mode) {
        isPlayingAudio = true;
        audioThread = new Thread(() -> {
            int sampleRate = 22050;
            int bufferSize = AudioTrack.getMinBufferSize(sampleRate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT);
            AudioTrack track = new AudioTrack.Builder()
                    .setAudioAttributes(new AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build())
                    .setAudioFormat(new AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build())
                    .setBufferSizeInBytes(bufferSize)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build();

            short[] buffer = new short[bufferSize];
            Random random = new Random();
            // Peaceful Spa Piano Melody Notes (C4, E4, G4, B4, A4, G4, E4, D4)
            double[] melodyNotes = {261.63, 329.63, 392.00, 493.88, 440.00, 392.00, 329.63, 293.66};
            long sampleCounter = 0;
            double notePhase = 0, padPhase = 0, pinkState = 0;
            track.play();

            while (isPlayingAudio) {
                for (int i = 0; i < buffer.length; i++) {
                    double timeSec = (double) sampleCounter / sampleRate;
                    // Each piano note lasts 1.25 seconds with soft decay envelope
                    int noteIdx = ((int) (timeSec / 1.25)) % melodyNotes.length;
                    double noteLocalTime = timeSec % 1.25;
                    double pianoEnv = Math.exp(-2.4 * noteLocalTime) * (1.0 - Math.exp(-40.0 * noteLocalTime));
                    double freq = melodyNotes[noteIdx];

                    // Rich piano-like harmonic (fundamental + soft 2nd harmonic)
                    double piano = (Math.sin(notePhase) * 0.75 + Math.sin(notePhase * 2.0) * 0.25) * 14000 * pianoEnv;
                    notePhase += (2.0 * Math.PI * freq) / sampleRate;

                    // Warm underlying pad
                    double pad = Math.sin(padPhase) * 3200;
                    padPhase += (2.0 * Math.PI * 130.81) / sampleRate;

                    // Filtered nature texture (Rain / Wind / Ocean)
                    double white = (random.nextDouble() * 2.0 - 1.0);
                    pinkState = 0.94 * pinkState + 0.06 * white;
                    double waveSwell = 0.5 + 0.5 * Math.sin(2.0 * Math.PI * 0.15 * timeSec);

                    double mix;
                    if (mode == 0) {
                        // Calm Piano Melody + soft pad
                        mix = piano + pad;
                    } else if (mode == 1) {
                        // Crystal Rain & Chimes
                        mix = piano * 0.75 + pinkState * 7500;
                    } else if (mode == 2) {
                        // Forest Wind & Harmony
                        mix = pad * 1.4 + pinkState * 8500 * waveSwell;
                    } else {
                        // Ocean Waves
                        mix = pad * 0.8 + pinkState * 12000 * waveSwell;
                    }

                    buffer[i] = (short) Math.max(-32000, Math.min(32000, mix));
                    sampleCounter++;
                }
                track.write(buffer, 0, buffer.length);
            }
            track.stop();
            track.release();
        });
        audioThread.start();
    }

    private void stopAmbientSound() {
        isPlayingAudio = false;
        if (audioThread != null) {
            audioThread.interrupt();
            audioThread = null;
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (timer != null) timer.cancel();
        stopAmbientSound();
    }
}
package com.guinho.detector;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.media.MediaPlayer;
import android.os.Build;
import android.os.IBinder;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

public class AudioService extends Service {

    public static final String ACTION_START = "com.guinho.detector.ACTION_START";
    public static final String ACTION_STOP = "com.guinho.detector.ACTION_STOP";
    public static final String EXTRA_AUDIO_RES_ID = "EXTRA_AUDIO_RES_ID";
    public static final String EXTRA_AUDIO_TITULO = "EXTRA_AUDIO_TITULO";

    private static final String CHANNEL_ID = "canal_aulas_audio";
    private static final int NOTIFICATION_ID = 101;

    private static MediaPlayer mediaPlayer;
    private static boolean isPlaying = false;
    private static String tituloAtual = "";
    private static int audioResIdAtual = -1;

    @Override
    public void onCreate() {
        super.onCreate();
        criarCanalNotificacao();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null || intent.getAction() == null) {
            return START_NOT_STICKY;
        }

        String action = intent.getAction();

        if (ACTION_START.equals(action)) {
            int resId = intent.getIntExtra(EXTRA_AUDIO_RES_ID, -1);
            String titulo = intent.getStringExtra(EXTRA_AUDIO_TITULO);

            if (resId != -1 && titulo != null) {
                if (isPlaying && mediaPlayer != null && audioResIdAtual == resId) {
                    return START_NOT_STICKY;
                }
                iniciarReproducao(resId, titulo);
            }
        } else if (ACTION_STOP.equals(action)) {
            encerrarServico();
        }

        return START_NOT_STICKY;
    }

    private void iniciarReproducao(int resId, String titulo) {
        liberarMediaPlayer();

        tituloAtual = titulo;
        audioResIdAtual = resId;

        mediaPlayer = MediaPlayer.create(this, resId);
        if (mediaPlayer == null) {
            encerrarServico();
            return;
        }

        mediaPlayer.setOnCompletionListener(mp -> encerrarServico());

        Notification notification = criarNotificacao(titulo);
        startForeground(NOTIFICATION_ID, notification);

        mediaPlayer.start();
        isPlaying = true;
    }

    private void encerrarServico() {
        liberarMediaPlayer();
        isPlaying = false;
        tituloAtual = "";
        audioResIdAtual = -1;

        stopForeground(STOP_FOREGROUND_REMOVE);
        stopSelf();
    }

    private void liberarMediaPlayer() {
        if (mediaPlayer != null) {
            try {
                if (mediaPlayer.isPlaying()) {
                    mediaPlayer.stop();
                }
                mediaPlayer.release();
            } catch (Exception ignored) {
            }
            mediaPlayer = null;
        }
    }

    private Notification criarNotificacao(String tituloAula) {
        Intent openAppIntent = new Intent(this, MainActivity.class);
        openAppIntent.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);

        PendingIntent pendingIntent = PendingIntent.getActivity(
                this,
                0,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("Aulas em áudio")
                .setContentText("Reproduzindo: " + tituloAula)
                .setSmallIcon(android.R.drawable.ic_media_play)
                .setContentIntent(pendingIntent)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .build();
    }

    private void criarCanalNotificacao() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Reprodução de Aulas",
                    NotificationManager.IMPORTANCE_LOW
            );
            channel.setDescription("Exibe a aula em áudio que está sendo reproduzida");
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }

    @Override
    public void onDestroy() {
        liberarMediaPlayer();
        isPlaying = false;
        super.onDestroy();
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    public static boolean isReproduzindo() {
        return isPlaying && mediaPlayer != null;
    }

    public static String getTituloAtual() {
        return tituloAtual;
    }

    public static int getPosicaoAtualMs() {
        if (isReproduzindo()) {
            try {
                return mediaPlayer.getCurrentPosition();
            } catch (Exception e) {
                return 0;
            }
        }
        return 0;
    }

    public static int getDuracaoTotalMs() {
        if (isReproduzindo()) {
            try {
                return mediaPlayer.getDuration();
            } catch (Exception e) {
                return 0;
            }
        }
        return 0;
    }
}

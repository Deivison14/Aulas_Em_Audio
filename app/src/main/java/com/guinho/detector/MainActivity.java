package com.guinho.detector;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.button.MaterialButton;

import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private LinearLayout layoutSelecao;
    private LinearLayout layoutReproducao;
    private RadioGroup radioGroupAulas;
    private MaterialButton btnReproduzir;
    private MaterialButton btnEncerrar;
    private TextView tvTituloAtual;
    private ProgressBar progressBarAula;
    private TextView tvTempoProgresso;

    private final Handler uiHandler = new Handler(Looper.getMainLooper());
    private final Runnable atualizadorProgresso = new Runnable() {
        @Override
        public void run() {
            atualizarInterface();
            uiHandler.postDelayed(this, 500);
        }
    };

    private final ActivityResultLauncher<String> requestNotificationPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (!isGranted) {
                    Toast.makeText(this, "Permissão de notificação negada. A barra de status não exibirá a aula.", Toast.LENGTH_LONG).show();
                }
                iniciarAulaSelecionada();
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        layoutSelecao = findViewById(R.id.layoutSelecao);
        layoutReproducao = findViewById(R.id.layoutReproducao);
        radioGroupAulas = findViewById(R.id.radioGroupAulas);
        btnReproduzir = findViewById(R.id.btnReproduzir);
        btnEncerrar = findViewById(R.id.btnEncerrar);
        tvTituloAtual = findViewById(R.id.tvTituloAtual);
        progressBarAula = findViewById(R.id.progressBarAula);
        tvTempoProgresso = findViewById(R.id.tvTempoProgresso);

        btnReproduzir.setOnClickListener(v -> verificarPermissaoEIniciar());
        btnEncerrar.setOnClickListener(v -> encerrarReproducao());
    }

    @Override
    protected void onResume() {
        super.onResume();
        atualizarInterface();
        uiHandler.post(atualizadorProgresso);
    }

    @Override
    protected void onPause() {
        super.onPause();
        uiHandler.removeCallbacks(atualizadorProgresso);
    }

    private void verificarPermissaoEIniciar() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                requestNotificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS);
                return;
            }
        }
        iniciarAulaSelecionada();
    }

    private void iniciarAulaSelecionada() {
        if (AudioService.isReproduzindo()) {
            atualizarInterface();
            return;
        }

        int selectedId = radioGroupAulas.getCheckedRadioButtonId();
        int audioResId;
        String tituloAula;

        if (selectedId == R.id.rbAula2) {
            audioResId = R.raw.aula_02;
            tituloAula = "Notificações no Android";
        } else {
            audioResId = R.raw.aula_01;
            tituloAula = "O que é um Service?";
        }

        Intent serviceIntent = new Intent(this, AudioService.class);
        serviceIntent.setAction(AudioService.ACTION_START);
        serviceIntent.putExtra(AudioService.EXTRA_AUDIO_RES_ID, audioResId);
        serviceIntent.putExtra(AudioService.EXTRA_AUDIO_TITULO, tituloAula);

        ContextCompat.startForegroundService(this, serviceIntent);

        uiHandler.postDelayed(this::atualizarInterface, 150);
    }

    private void encerrarReproducao() {
        Intent stopIntent = new Intent(this, AudioService.class);
        stopIntent.setAction(AudioService.ACTION_STOP);
        startService(stopIntent);

        mostrarTelaSelecao();
    }

    private void atualizarInterface() {
        if (AudioService.isReproduzindo()) {
            layoutSelecao.setVisibility(View.GONE);
            layoutReproducao.setVisibility(View.VISIBLE);

            tvTituloAtual.setText(AudioService.getTituloAtual());

            int atualMs = AudioService.getPosicaoAtualMs();
            int totalMs = AudioService.getDuracaoTotalMs();

            if (totalMs > 0) {
                progressBarAula.setMax(totalMs);
                progressBarAula.setProgress(atualMs);
                tvTempoProgresso.setText(String.format(
                        Locale.getDefault(),
                        "%s de %s",
                        formatarTempo(atualMs),
                        formatarTempo(totalMs)
                ));
            }
        } else {
            mostrarTelaSelecao();
        }
    }

    private void mostrarTelaSelecao() {
        layoutReproducao.setVisibility(View.GONE);
        layoutSelecao.setVisibility(View.VISIBLE);
        progressBarAula.setProgress(0);
    }

    private String formatarTempo(int milissegundos) {
        int totalSegundos = milissegundos / 1000;
        int minutos = totalSegundos / 60;
        int segundos = totalSegundos % 60;
        return String.format(Locale.getDefault(), "%02d:%02d", minutos, segundos);
    }
}

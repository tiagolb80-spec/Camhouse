package br.com.camhouse.app;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.FrameLayout;
import androidx.media3.common.MediaItem;
import androidx.media3.common.Player;
import androidx.media3.common.PlaybackException;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.rtsp.RtspMediaSource;
import androidx.media3.ui.PlayerView;

public class CameraPlayerActivity extends Activity {
    private ExoPlayer player;
    private PlayerView playerView;
    private TextView status;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(3,7,17));
        getWindow().setNavigationBarColor(Color.rgb(3,7,17));
        String url = getIntent().getStringExtra("rtsp_url");

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.rgb(3,7,17));
        TextView title = new TextView(this);
        title.setText("CAMHOUSE  •  CÂMERA AO VIVO");
        title.setTextColor(Color.WHITE);
        title.setTextSize(15);
        title.setPadding(18,18,18,18);
        title.setGravity(Gravity.CENTER_VERTICAL);
        root.addView(title,new LinearLayout.LayoutParams(-1,-2));

        FrameLayout frame = new FrameLayout(this);
        frame.setBackgroundColor(Color.BLACK);
        root.addView(frame,new LinearLayout.LayoutParams(-1,0,1));
        playerView = new PlayerView(this);
        playerView.setUseController(true);
        frame.addView(playerView,new FrameLayout.LayoutParams(-1,-1));

        status = new TextView(this);
        status.setText("Conectando à câmera na rede local…");
        status.setTextColor(Color.rgb(125,201,255));
        status.setTextSize(12);
        status.setPadding(16,14,16,14);
        root.addView(status,new LinearLayout.LayoutParams(-1,-2));
        setContentView(root);

        if (url == null || !url.startsWith("rtsp://")) {
            status.setText("Endereço RTSP inválido. Confira o cadastro da câmera.");
            return;
        }

        try {
            player = new ExoPlayer.Builder(this).build();
            playerView.setPlayer(player);
            player.addListener(new Player.Listener() {
                @Override public void onPlaybackStateChanged(int s) {
                    if (s == Player.STATE_BUFFERING) status.setText("Estabelecendo transmissão…");
                    else if (s == Player.STATE_READY) status.setText("Transmissão ao vivo • conexão local");
                    else if (s == Player.STATE_ENDED) status.setText("A transmissão foi encerrada pela câmera.");
                }
                @Override public void onPlayerError(PlaybackException e) {
                    android.util.Log.e("CamhouseRTSP", "Erro de reprodução RTSP", e);
                    status.setText("Falha na transmissão: " + e.getErrorCodeName() + ". Verifique a conexão Wi-Fi e o endereço RTSP.");
                }
            });
            RtspMediaSource.Factory factory = new RtspMediaSource.Factory()\n                    .setForceUseRtpTcp(true)\n                    .setTimeoutMs(15000);
            player.setMediaSource(factory.createMediaSource(MediaItem.fromUri(url)));
            player.prepare();
            player.play();
        } catch (Exception e) {
            android.util.Log.e("CamhouseRTSP", "Falha ao inicializar player", e);
            status.setText("Não foi possível iniciar o player: " + e.getClass().getSimpleName());
        }
    }

    @Override protected void onStart() {
        super.onStart();
        if (player != null) player.play();
    }

    @Override protected void onStop() {
        if (player != null) player.pause();
        super.onStop();
    }

    @Override protected void onDestroy() {
        if (playerView != null) playerView.setPlayer(null);
        if (player != null) {
            player.release();
            player = null;
        }
        super.onDestroy();
    }
}
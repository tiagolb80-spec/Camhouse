package br.com.camhouse.app;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.FrameLayout;
import android.net.Uri;
import java.net.Socket;
import java.net.InetSocketAddress;
import java.io.IOException;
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
        String cameraHost = getIntent().getStringExtra("camera_host");
        int cameraPort = getIntent().getIntExtra("camera_port", 554);
        if (cameraHost == null && url != null) cameraHost = Uri.parse(url).getHost();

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

        if (cameraHost == null || cameraHost.isEmpty()) {
            status.setText("Não foi possível identificar o endereço da câmera.");
            return;
        }
        status.setText("Verificando acesso à câmera na rede local…");
        final String targetHost = cameraHost;
        final int targetPort = cameraPort > 0 && cameraPort <= 65535 ? cameraPort : 554;
        new Thread(() -> {
            try (Socket socket = new Socket()) {
                socket.connect(new InetSocketAddress(targetHost, targetPort), 3500);
                runOnUiThread(() -> startRtspPlayer(url));
            } catch (IOException e) {
                android.util.Log.w("CamhouseRTSP", "Câmera inacessível em " + targetHost + ":" + targetPort, e);
                runOnUiThread(() -> status.setText(
                        "Câmera não encontrada em " + targetHost + ":" + targetPort +
                        ". Se você está fora de casa, conecte o celular ao Wi-Fi da câmera. " +
                        "Se já está em casa, confira se a câmera está ligada e se o IP não mudou."));
            }
        }, "Camhouse-connection-check").start();
    }

    private void startRtspPlayer(String url) {
        try {
            player = new ExoPlayer.Builder(this).build();
            playerView.setPlayer(player);
            player.addListener(new Player.Listener() {
                @Override public void onPlaybackStateChanged(int s) {
                    if (s == Player.STATE_BUFFERING) status.setText("Conectando ao fluxo RTSP…");
                    else if (s == Player.STATE_READY) status.setText("Transmissão ao vivo • conexão local");
                    else if (s == Player.STATE_ENDED) status.setText("A transmissão foi encerrada pela câmera.");
                }
                @Override public void onPlayerError(PlaybackException e) {
                    android.util.Log.e("CamhouseRTSP", "Erro de reprodução RTSP: " + e.getErrorCodeName(), e);
                    String detail = e.getCause() == null ? "" : " (" + e.getCause().getClass().getSimpleName() + ")";
                    status.setText("Falha RTSP: " + e.getErrorCodeName() + detail +
                            ". A câmera foi alcançada, mas recusou ou não iniciou o fluxo. Confira usuário, senha e caminho RTSP.");
                }
            });
            RtspMediaSource.Factory factory = new RtspMediaSource.Factory()
                    .setForceUseRtpTcp(true)
                    .setTimeoutMs(15000);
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
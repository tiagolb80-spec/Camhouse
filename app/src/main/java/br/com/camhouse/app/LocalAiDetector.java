package br.com.camhouse.app;

import android.graphics.Bitmap;

import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.objects.DetectedObject;
import com.google.mlkit.vision.objects.ObjectDetection;
import com.google.mlkit.vision.objects.ObjectDetector;
import com.google.mlkit.vision.objects.defaults.ObjectDetectorOptions;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Primeira camada de inferência visual local do Camhouse.
 *
 * O bitmap é processado pelo ML Kit no dispositivo; esta classe não envia
 * quadros, imagens ou resultados para um servidor Camhouse.
 *
 * Limite importante: o modelo padrão do ML Kit detecta/acompanha objetos e
 * oferece rótulos genéricos. Ele NÃO deve ser tratado como classificador
 * confiável de pessoa/veículo/animal. Para essas classes será integrado um
 * modelo de vigilância treinado para esse fim, após validar desempenho no
 * hardware Android alvo.
 */
public final class LocalAiDetector {
    public interface Listener {
        void onResult(List<ObjectResult> results);
        void onError(Exception error);
    }

    public static final class ObjectResult {
        public final int trackingId;
        public final float left;
        public final float top;
        public final float right;
        public final float bottom;
        public final List<String> labels;

        ObjectResult(DetectedObject object) {
            trackingId = object.getTrackingId() == null ? -1 : object.getTrackingId();
            left = object.getBoundingBox().left;
            top = object.getBoundingBox().top;
            right = object.getBoundingBox().right;
            bottom = object.getBoundingBox().bottom;
            List<String> values = new ArrayList<>();
            for (DetectedObject.Label label : object.getLabels()) {
                values.add(label.getText() + ":" + label.getConfidence());
            }
            labels = Collections.unmodifiableList(values);
        }
    }

    private final ObjectDetector detector;

    public LocalAiDetector() {
        ObjectDetectorOptions options = new ObjectDetectorOptions.Builder()
                .setDetectorMode(ObjectDetectorOptions.STREAM_MODE)
                .enableMultipleObjects()
                .enableClassification()
                .build();
        detector = ObjectDetection.getClient(options);
    }

    public void analyze(Bitmap frame, Listener listener) {
        if (frame == null || listener == null) {
            throw new IllegalArgumentException("Imagem e listener são obrigatórios.");
        }
        InputImage image = InputImage.fromBitmap(frame, 0);
        detector.process(image)
                .addOnSuccessListener(objects -> {
                    List<ObjectResult> results = new ArrayList<>();
                    for (DetectedObject object : objects) {
                        results.add(new ObjectResult(object));
                    }
                    listener.onResult(Collections.unmodifiableList(results));
                })
                .addOnFailureListener(listener::onError);
    }

    public void close() {
        detector.close();
    }
}

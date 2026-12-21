package com.signbridge.ai;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.pm.PackageManager;
import android.graphics.Matrix;
import android.graphics.SurfaceTexture;
import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraCaptureSession;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraDevice;
import android.hardware.camera2.CameraManager;
import android.hardware.camera2.CaptureRequest;
import android.hardware.camera2.params.StreamConfigurationMap;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Size;
import android.view.Surface;
import android.view.TextureView;
import android.widget.Button;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import java.util.Collections;

public class SignRecognitionActivity extends AppCompatActivity {

    private TextureView preview;
    private Button cameraButton;
    private TextView statusText;

    private CameraDevice camera;
    private CameraCaptureSession session;
    private Surface previewSurface;

    private Size previewSize;
    private int sensorOrientation;

    private boolean resumed;
    private boolean cameraRequested;
    private boolean opening;
    private int cameraGeneration;

    private final Handler mainHandler =
            new Handler(Looper.getMainLooper());

    private ActivityResultLauncher<String> cameraPermission;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_sign_recognition);

        preview = findViewById(R.id.signCameraPreview);
        cameraButton = findViewById(R.id.signCameraButton);
        statusText = findViewById(R.id.signCameraStatus);

        TextView backButton = findViewById(R.id.signBackButton);

        backButton.setOnClickListener(v -> finish());

        // Request camera permission
        cameraPermission = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                granted -> {
                    if (granted) {
                        cameraRequested = true;
                        updateButton();
                        openIfReady();
                    } else {
                        cameraRequested = false;
                        statusText.setText(
                                "Camera permission is required");
                        updateButton();
                    }
                });

        // Open or close the camera
        cameraButton.setOnClickListener(v -> {

            if (cameraRequested) {

                cameraRequested = false;
                closeCamera();

                statusText.setText("Camera off");
                updateButton();

            } else if (ContextCompat.checkSelfPermission(
                    this, Manifest.permission.CAMERA)
                    == PackageManager.PERMISSION_GRANTED) {

                cameraRequested = true;
                updateButton();
                openIfReady();

            } else {

                cameraPermission.launch(
                        Manifest.permission.CAMERA);
            }
        });

        preview.setSurfaceTextureListener(
                new TextureView.SurfaceTextureListener() {

                    @Override
                    public void onSurfaceTextureAvailable(
                            SurfaceTexture texture, int width, int height) {
                        openIfReady();
                    }

                    @Override
                    public void onSurfaceTextureSizeChanged(
                            SurfaceTexture texture, int width, int height) {
                        configurePreview(width, height);
                    }

                    @Override
                    public boolean onSurfaceTextureDestroyed(
                            SurfaceTexture texture) {
                        closeCamera();
                        return true;
                    }

                    @Override
                    public void onSurfaceTextureUpdated(
                            SurfaceTexture texture) {
                    }
                });
    }

    @SuppressLint("MissingPermission")
    private void openIfReady() {

        if (!resumed || !cameraRequested ||
                !preview.isAvailable() || opening ||
                camera != null) return;

        if (ContextCompat.checkSelfPermission(
                this, Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) return;

        CameraManager manager =
                (CameraManager) getSystemService(CAMERA_SERVICE);

        try {

            String selected = null;

            for (String id : manager.getCameraIdList()) {

                CameraCharacteristics info =
                        manager.getCameraCharacteristics(id);

                if (selected == null) selected = id;

                Integer facing = info.get(
                        CameraCharacteristics.LENS_FACING);
                if (facing != null &&
                        facing == CameraCharacteristics.LENS_FACING_FRONT) {
                    selected = id;
                    break;

                }
            }

            if (selected == null) {
                cameraFailed("No camera is available");
                return;
            }

            CameraCharacteristics info =
                    manager.getCameraCharacteristics(selected);

            Integer orientation = info.get(
                    CameraCharacteristics.SENSOR_ORIENTATION);

            sensorOrientation =
                    orientation == null ? 90 : orientation;

            StreamConfigurationMap map = info.get(
                    CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP);

            Size[] sizes = map == null
                    ? null
                    : map.getOutputSizes(SurfaceTexture.class);

            if (sizes == null || sizes.length == 0) {
                cameraFailed("Camera preview is unavailable");
                return;
            }

            previewSize = chooseSize(
                    sizes, preview.getWidth(), preview.getHeight());

            final int generation = ++cameraGeneration;

            opening = true;
            statusText.setText("Opening camera...");

            manager.openCamera(selected,
                    new CameraDevice.StateCallback() {

                        @Override
                        public void onOpened(CameraDevice device) {

                            if (generation != cameraGeneration ||
                                    !resumed || !cameraRequested ||
                                    !preview.isAvailable()) {
                                device.close();
                                return;
                            }

                            opening = false;
                            camera = device;

                            startPreview(device, generation);
                        }

                        @Override
                        public void onDisconnected(CameraDevice device) {

                            device.close();

                            if (generation == cameraGeneration) {
                                cameraFailed("Camera disconnected");
                            }
                        }

                        @Override
                        public void onError(CameraDevice device, int error) {

                            device.close();

                            if (generation == cameraGeneration) {
                                cameraFailed("Camera could not be opened");
                            }
                        }
                    }, mainHandler);

        } catch (CameraAccessException | SecurityException e) {

            cameraFailed("Camera could not be opened");
        }
    }

    private Size chooseSize(Size[] sizes, int width, int height) {

        int rotation = relativeRotation();

        Size best = sizes[0];
        double bestScore = Double.MAX_VALUE;

        double targetRatio =
                Math.max(1, width) / (double) Math.max(1, height);

        for (Size size : sizes) {

            boolean swap = rotation == 90 || rotation == 270;

            double w = swap ? size.getHeight() : size.getWidth();
            double h = swap ? size.getWidth() : size.getHeight();

            double ratioError =
                    Math.abs(Math.log((w / h) / targetRatio));

            double sizeError = Math.abs(Math.log(
                    (size.getWidth() * (double) size.getHeight())
                            / 921600.0));

            double score = ratioError + 0.12 * sizeError;

            if (score < bestScore) {
                bestScore = score;
                best = size;
            }
        }

        return best;
    }

    private int relativeRotation() {

        int rotation = getWindowManager()
                .getDefaultDisplay().getRotation();

        int degrees = rotation == Surface.ROTATION_90 ? 90
                : rotation == Surface.ROTATION_180 ? 180
                : rotation == Surface.ROTATION_270 ? 270
                : 0;

        return (sensorOrientation - degrees + 360) % 360;
    }

    private void configurePreview(int width, int height) {

        if (previewSize == null || width == 0 || height == 0) {
            return;
        }

        int rotation = getWindowManager()
                .getDefaultDisplay().getRotation();

        int degrees = rotation == Surface.ROTATION_90 ? 90
                : rotation == Surface.ROTATION_180 ? 180
                : rotation == Surface.ROTATION_270 ? 270
                : 0;

        boolean swap = sensorOrientation == 90
                || sensorOrientation == 270;

        float naturalWidth = swap
                ? previewSize.getHeight()
                : previewSize.getWidth();

        float naturalHeight = swap
                ? previewSize.getWidth()
                : previewSize.getHeight();

        boolean displaySwapped = degrees == 90 || degrees == 270;

        float rotatedWidth = displaySwapped
                ? naturalHeight : naturalWidth;

        float rotatedHeight = displaySwapped
                ? naturalWidth : naturalHeight;

        float scale = Math.max(
                width / rotatedWidth,
                height / rotatedHeight
        );

        Matrix matrix = new Matrix();

        matrix.setScale(
                naturalWidth / width,
                naturalHeight / height
        );

        matrix.postTranslate(
                -naturalWidth / 2f,
                -naturalHeight / 2f
        );

        matrix.postRotate(-degrees);
        matrix.postScale(scale, scale);

        matrix.postTranslate(
                width / 2f,
                height / 2f
        );

        preview.setTransform(matrix);
    }

    private void startPreview(CameraDevice device, int generation) {

        SurfaceTexture texture = preview.getSurfaceTexture();

        if (texture == null || previewSize == null) {
            cameraFailed("Camera preview is unavailable");
            return;
        }

        texture.setDefaultBufferSize(
                previewSize.getWidth(), previewSize.getHeight());

        configurePreview(preview.getWidth(), preview.getHeight());

        previewSurface = new Surface(texture);

        try {

            CaptureRequest.Builder request =
                    device.createCaptureRequest(
                            CameraDevice.TEMPLATE_PREVIEW);

            request.addTarget(previewSurface);

            device.createCaptureSession(
                    Collections.singletonList(previewSurface),
                    new CameraCaptureSession.StateCallback() {

                        @Override
                        public void onConfigured(
                                CameraCaptureSession configured) {

                            if (generation != cameraGeneration ||
                                    camera != device) {
                                configured.close();
                                return;
                            }

                            session = configured;

                            try {

                                session.setRepeatingRequest(
                                        request.build(), null, mainHandler);

                                statusText.setText("Camera preview ready");

                            } catch (CameraAccessException |
                                     IllegalStateException e) {

                                cameraFailed(
                                        "Camera preview could not start");
                            }
                        }

                        @Override
                        public void onConfigureFailed(
                                CameraCaptureSession failed) {

                            failed.close();

                            if (generation == cameraGeneration) {
                                cameraFailed(
                                        "Camera preview could not start");
                            }
                        }
                    }, mainHandler);

        } catch (CameraAccessException | IllegalStateException e) {

            cameraFailed("Camera preview could not start");
        }
    }

    private void cameraFailed(String message) {

        cameraRequested = false;

        closeCamera();

        statusText.setText(message);
        updateButton();
    }

    private void updateButton() {

        cameraButton.setText(
                cameraRequested ? "Close Camera" : "Open Camera");
    }

    private void closeCamera() {

        ++cameraGeneration;
        opening = false;

        if (session != null) {
            session.close();
            session = null;
        }

        if (camera != null) {
            camera.close();
            camera = null;
        }

        if (previewSurface != null) {
            previewSurface.release();
            previewSurface = null;
        }
    }

    @Override
    protected void onResume() {
        super.onResume();

        resumed = true;
        openIfReady();
    }

    @Override
    protected void onPause() {

        resumed = false;
        closeCamera();

        super.onPause();
    }
}
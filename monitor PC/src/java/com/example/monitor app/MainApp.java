package com.example.monitorapp;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.stage.Stage;

import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;

public class MainApp extends Application {

    private Label tvStatus;
    private Label tvConnectedDevice;
    private Label tvLocalIp;
    private ImageView ivRemoteScreen;
    private Button btnStartServer;
    private Button btnStopServer;

    private ServerSocket serverVideoSocket;
    private ServerSocket serverTouchSocket;
    private Socket clientVideoSocket;
    private Socket clientTouchSocket;

    private boolean isServerRunning = false;
    private boolean isClientConnected = false;

    private int screenWidth = 0;
    private int screenHeight = 0;

    private static final int VIDEO_PORT = 5555;
    private static final int TOUCH_PORT = 5557;
    private static final String FIXED_IP = "10.162.97.207";

    @Override
    public void start(Stage stage) {

        tvStatus = new Label("Status: Not Connected 🔴");
        tvConnectedDevice = new Label("No device connected");
        tvLocalIp = new Label("Monitor IP: " + FIXED_IP +
                " | Video: " + VIDEO_PORT + " | Touch: " + TOUCH_PORT);

        ivRemoteScreen = new ImageView();
        ivRemoteScreen.setPreserveRatio(true);
        ivRemoteScreen.setFitWidth(900);

        btnStartServer = new Button("▶ START SERVER");
        btnStopServer = new Button("⏹ STOP SERVER");
        btnStopServer.setDisable(true);

        btnStartServer.setOnAction(e -> startServer());
        btnStopServer.setOnAction(e -> stopServer());

        VBox root = new VBox(10,
                tvStatus,
                tvConnectedDevice,
                tvLocalIp,
                new HBox(10, btnStartServer, btnStopServer),
                ivRemoteScreen
        );
        root.setStyle("-fx-padding:16; -fx-background-color:#F5F5F5;");

        stage.setTitle("🖥 Monitor App");
        stage.setScene(new Scene(root, 1100, 700));
        stage.show();
    }

    private void startServer() {
        new Thread(() -> {
            try {
                Platform.runLater(() -> {
                    tvStatus.setText("Status: Starting server...");
                    btnStartServer.setDisable(true);
                });

                serverVideoSocket = new ServerSocket(VIDEO_PORT);
                serverTouchSocket = new ServerSocket(TOUCH_PORT);
                isServerRunning = true;

                Platform.runLater(() ->
                        tvStatus.setText("Status: Waiting for device..."));

                clientVideoSocket = serverVideoSocket.accept();
                clientTouchSocket = serverTouchSocket.accept();

                isClientConnected = true;
                String clientIp = clientVideoSocket.getInetAddress().getHostAddress();

                Platform.runLater(() -> {
                    tvStatus.setText("Status: Connected 🟢");
                    tvConnectedDevice.setText("Connected to: " + clientIp);
                    btnStopServer.setDisable(false);
                });

                receiveFrames();

            } catch (Exception e) {
                Platform.runLater(() -> {
                    tvStatus.setText("Status: Server failed");
                    btnStartServer.setDisable(false);
                });
            }
        }).start();
    }

    private void receiveFrames() {
        new Thread(() -> {
            try {
                DataInputStream input =
                        new DataInputStream(new BufferedInputStream(clientVideoSocket.getInputStream()));

                while (isServerRunning && isClientConnected) {
                    int frameSize = input.readInt();
                    byte[] frameData = new byte[frameSize];
                    input.readFully(frameData);

                    Image image = new Image(new ByteArrayInputStream(frameData));
                    screenWidth = (int) image.getWidth();
                    screenHeight = (int) image.getHeight();

                    Platform.runLater(() -> ivRemoteScreen.setImage(image));
                }

            } catch (Exception e) {
                Platform.runLater(this::stopServer);
            }
        }).start();
    }

    private void stopServer() {
        isServerRunning = false;
        isClientConnected = false;

        try {
            if (clientVideoSocket != null) clientVideoSocket.close();
            if (clientTouchSocket != null) clientTouchSocket.close();
            if (serverVideoSocket != null) serverVideoSocket.close();
            if (serverTouchSocket != null) serverTouchSocket.close();
        } catch (Exception ignored) {}

        Platform.runLater(() -> {
            tvStatus.setText("Status: Disconnected 🔴");
            tvConnectedDevice.setText("No device connected");
            ivRemoteScreen.setImage(null);
            btnStartServer.setDisable(false);
            btnStopServer.setDisable(true);
        });
    }

    @Override
    public void stop() {
        stopServer();
    }

    public static void main(String[] args) {
        launch();
    }
}

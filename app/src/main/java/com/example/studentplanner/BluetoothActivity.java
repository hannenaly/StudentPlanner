
package com.example.studentplanner;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothServerSocket;
import android.bluetooth.BluetoothSocket;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.OpenableColumns;
import android.provider.Settings;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.UUID;

public class BluetoothActivity extends Activity {

    private BluetoothAdapter bluetoothAdapter;
    private BluetoothSocket bluetoothSocket;
    private BluetoothServerSocket serverSocket;

    private TextView tvBluetoothStatus;
    private TextView tvMessages;
    private TextView tvFileInfo;

    private EditText etMessage;
    private ListView lvBluetoothDevices;

    private final ArrayList<BluetoothDevice> devices = new ArrayList<>();
    private ArrayAdapter<String> deviceAdapter;

    private static final int REQUEST_PERMISSIONS = 100;
    private static final int REQUEST_ENABLE_BT = 101;
    private static final int REQUEST_FILE = 102;

    private static final int TYPE_MESSAGE = 1;
    private static final int TYPE_FILE = 2;

    private static final UUID APP_UUID =
            UUID.fromString("fa87c0d0-afac-11de-8a39-0800200c9a66");

    private final Object outputLock = new Object();

    private volatile boolean receiverRegistered = false;
    private volatile boolean readerRunning = false;

    private final BroadcastReceiver bluetoothReceiver =
            new BroadcastReceiver() {

                @Override
                public void onReceive(Context context, Intent intent) {

                    String action = intent.getAction();

                    if (BluetoothDevice.ACTION_FOUND.equals(action)) {

                        BluetoothDevice device;

                        if (Build.VERSION.SDK_INT >= 33) {
                            device = intent.getParcelableExtra(
                                    BluetoothDevice.EXTRA_DEVICE,
                                    BluetoothDevice.class
                            );
                        } else {
                            device = intent.getParcelableExtra(
                                    BluetoothDevice.EXTRA_DEVICE
                            );
                        }

                        if (device != null) {
                            addDevice(device);
                        }
                    }

                    if (BluetoothAdapter.ACTION_DISCOVERY_FINISHED.equals(action)) {
                        setStatus("Search finished");
                    }

                    if (BluetoothAdapter.ACTION_STATE_CHANGED.equals(action)) {
                        updateBluetoothStatus();
                    }
                }
            };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_bluetooth);

        tvBluetoothStatus = findViewById(R.id.tvBluetoothStatus);
        tvMessages = findViewById(R.id.tvMessages);
        tvFileInfo = findViewById(R.id.tvFileInfo);

        etMessage = findViewById(R.id.etMessage);
        lvBluetoothDevices = findViewById(R.id.lvBluetoothDevices);

        Button btnEnableBluetooth = findViewById(R.id.btnEnableBluetooth);
        Button btnDisableBluetooth = findViewById(R.id.btnDisableBluetooth);
        Button btnDiscoverable = findViewById(R.id.btnDiscoverable);
        Button btnSearchDevices = findViewById(R.id.btnSearchDevices);
        Button btnRefreshDevices = findViewById(R.id.btnRefreshDevices);
        Button btnWaitConnection = findViewById(R.id.btnWaitConnection);
        Button btnDisconnect = findViewById(R.id.btnDisconnect);
        Button btnSendMessage = findViewById(R.id.btnSendMessage);
        Button btnSendFile = findViewById(R.id.btnSendFile);

        bluetoothAdapter = BluetoothAdapter.getDefaultAdapter();

        deviceAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_list_item_1,
                new ArrayList<>()
        );

        lvBluetoothDevices.setAdapter(deviceAdapter);

        if (bluetoothAdapter == null) {
            setStatus("Bluetooth is not supported");
            return;
        }

        registerBluetoothReceiver();

        btnEnableBluetooth.setOnClickListener(v -> enableBluetooth());
        btnDisableBluetooth.setOnClickListener(v -> openBluetoothSettings());
        btnDiscoverable.setOnClickListener(v -> makeDiscoverable());
        btnSearchDevices.setOnClickListener(v -> searchDevices());
        btnRefreshDevices.setOnClickListener(v -> loadPairedDevices());
        btnWaitConnection.setOnClickListener(v -> startServer());
        btnDisconnect.setOnClickListener(v -> disconnect());
        btnSendMessage.setOnClickListener(v -> sendMessage());
        btnSendFile.setOnClickListener(v -> chooseFile());

        lvBluetoothDevices.setOnItemClickListener(
                (parent, view, position, id) -> {
                    if (position < devices.size()) {
                        connectToDevice(devices.get(position));
                    }
                }
        );

        if (hasPermissions()) {
            updateBluetoothStatus();
            loadPairedDevices();
        } else {
            requestBluetoothPermissions();
        }
    }

    private boolean hasPermissions() {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {

            return checkSelfPermission(
                    Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED

                    && checkSelfPermission(
                    Manifest.permission.BLUETOOTH_SCAN
            ) == PackageManager.PERMISSION_GRANTED

                    && checkSelfPermission(
                    Manifest.permission.BLUETOOTH_ADVERTISE
            ) == PackageManager.PERMISSION_GRANTED;

        } else {

            return checkSelfPermission(
                    Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED;
        }
    }

    private void requestBluetoothPermissions() {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {

            requestPermissions(
                    new String[]{
                            Manifest.permission.BLUETOOTH_CONNECT,
                            Manifest.permission.BLUETOOTH_SCAN,
                            Manifest.permission.BLUETOOTH_ADVERTISE
                    },
                    REQUEST_PERMISSIONS
            );

        } else {

            requestPermissions(
                    new String[]{
                            Manifest.permission.ACCESS_FINE_LOCATION
                    },
                    REQUEST_PERMISSIONS
            );
        }
    }

    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            String[] permissions,
            int[] grantResults) {

        super.onRequestPermissionsResult(
                requestCode,
                permissions,
                grantResults
        );

        if (requestCode == REQUEST_PERMISSIONS) {

            if (hasPermissions()) {
                updateBluetoothStatus();
                loadPairedDevices();
            } else {
                Toast.makeText(
                        this,
                        "Bluetooth permissions are required",
                        Toast.LENGTH_LONG
                ).show();
            }
        }
    }

    private void setStatus(String message) {
        runOnUiThread(() -> tvBluetoothStatus.setText(message));
    }

    @SuppressLint("MissingPermission")
    private void updateBluetoothStatus() {

        if (bluetoothAdapter == null) {
            setStatus("Bluetooth is not supported");
            return;
        }

        if (!hasPermissions()) {
            setStatus("Bluetooth permissions are required");
            return;
        }

        try {
            if (bluetoothAdapter.isEnabled()) {
                setStatus("Bluetooth: ON");
            } else {
                setStatus("Bluetooth: OFF");
            }
        } catch (SecurityException e) {
            setStatus("Bluetooth permission denied");
        }
    }

    @SuppressLint("MissingPermission")
    private void enableBluetooth() {

        if (!hasPermissions()) {
            requestBluetoothPermissions();
            return;
        }

        try {

            if (!bluetoothAdapter.isEnabled()) {

                Intent intent = new Intent(
                        BluetoothAdapter.ACTION_REQUEST_ENABLE
                );

                startActivityForResult(intent, REQUEST_ENABLE_BT);

            } else {

                Toast.makeText(
                        this,
                        "Bluetooth is already enabled",
                        Toast.LENGTH_SHORT
                ).show();
            }

        } catch (SecurityException e) {
            setStatus("Bluetooth permission denied");
        }
    }

    private void openBluetoothSettings() {

        try {

            Intent intent = new Intent(
                    Settings.ACTION_BLUETOOTH_SETTINGS
            );

            startActivity(intent);

        } catch (Exception e) {

            Toast.makeText(
                    this,
                    "Could not open Bluetooth settings",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    private void registerBluetoothReceiver() {

        IntentFilter filter = new IntentFilter();

        filter.addAction(BluetoothDevice.ACTION_FOUND);
        filter.addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED);
        filter.addAction(BluetoothAdapter.ACTION_STATE_CHANGED);

        try {

            if (Build.VERSION.SDK_INT >= 33) {

                registerReceiver(
                        bluetoothReceiver,
                        filter,
                        Context.RECEIVER_EXPORTED
                );

            } else {

                registerReceiver(bluetoothReceiver, filter);
            }

            receiverRegistered = true;

        } catch (Exception e) {
            setStatus("Could not register Bluetooth receiver");
        }
    }

    @SuppressLint("MissingPermission")
    private void loadPairedDevices() {

        if (!hasPermissions()) {
            requestBluetoothPermissions();
            return;
        }

        if (bluetoothAdapter == null) {
            return;
        }

        devices.clear();
        deviceAdapter.clear();

        try {

            if (!bluetoothAdapter.isEnabled()) {
                setStatus("Turn on Bluetooth first");
                return;
            }

            for (BluetoothDevice device :
                    bluetoothAdapter.getBondedDevices()) {

                addDevice(device);
            }

            if (devices.isEmpty()) {
                setStatus("No paired devices found");
            } else {
                setStatus("Paired devices loaded");
            }

        } catch (SecurityException e) {
            setStatus("Permission denied");
        }
    }

    @SuppressLint("MissingPermission")
    private void addDevice(BluetoothDevice device) {

        try {

            for (BluetoothDevice oldDevice : devices) {

                if (oldDevice.getAddress().equals(device.getAddress())) {
                    return;
                }
            }

            devices.add(device);

            String name = device.getName();

            if (name == null || name.isEmpty()) {
                name = "Unknown Device";
            }

            deviceAdapter.add(
                    name + "\n" + device.getAddress()
            );

        } catch (SecurityException e) {
            setStatus("Cannot access device information");
        }
    }

    @SuppressLint("MissingPermission")
    private void searchDevices() {

        if (!hasPermissions()) {
            requestBluetoothPermissions();
            return;
        }

        // Android 12+ hides discovered devices without location permission
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {

            requestPermissions(
                    new String[]{
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                    },
                    REQUEST_PERMISSIONS
            );
            setStatus("Allow precise location, then search again");
            return;
        }

        try {

            if (!bluetoothAdapter.isEnabled()) {
                enableBluetooth();
                return;
            }

            if (bluetoothAdapter.isDiscovering()) {
                bluetoothAdapter.cancelDiscovery();
            }

            devices.clear();
            deviceAdapter.clear();

            loadPairedDevices();

            boolean started = bluetoothAdapter.startDiscovery();

            if (started) {
                setStatus("Searching for nearby devices...");
            } else {
                setStatus("Search could not start");
            }

        } catch (SecurityException e) {
            setStatus("Bluetooth permission denied");
        }
    }

    @SuppressLint("MissingPermission")
    private void makeDiscoverable() {

        if (!hasPermissions()) {
            requestBluetoothPermissions();
            return;
        }

        try {

            if (!bluetoothAdapter.isEnabled()) {
                enableBluetooth();
                return;
            }

            Intent intent = new Intent(
                    BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE
            );

            intent.putExtra(
                    BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION,
                    300
            );

            startActivity(intent);

        } catch (SecurityException e) {
            setStatus("Cannot enable discoverable mode");
        }
    }

    @SuppressLint("MissingPermission")
    private void startServer() {

        if (!hasPermissions()) {
            requestBluetoothPermissions();
            return;
        }

        if (!bluetoothAdapter.isEnabled()) {
            enableBluetooth();
            return;
        }

        if (serverSocket != null) {
            setStatus("Already waiting for connection");
            return;
        }

        new Thread(() -> {

            BluetoothServerSocket localServer = null;

            try {

                localServer =
                        bluetoothAdapter.listenUsingRfcommWithServiceRecord(
                                "StudentPlanner",
                                APP_UUID
                        );

                serverSocket = localServer;

                setStatus("Waiting for connection...");

                BluetoothSocket acceptedSocket =
                        localServer.accept();

                bluetoothSocket = acceptedSocket;

                localServer.close();
                serverSocket = null;

                setStatus("Device Connected!");

                startReader(acceptedSocket);

            } catch (Exception e) {

                setStatus("Connection failed");

            } finally {

                try {
                    if (localServer != null) {
                        localServer.close();
                    }
                } catch (Exception ignored) {
                }

                serverSocket = null;
            }

        }).start();
    }

    @SuppressLint("MissingPermission")
    private void connectToDevice(BluetoothDevice device) {

        if (!hasPermissions()) {
            requestBluetoothPermissions();
            return;
        }

        if (!bluetoothAdapter.isEnabled()) {
            enableBluetooth();
            return;
        }

        setStatus("Connecting...");

        new Thread(() -> {

            BluetoothSocket socket = null;

            try {

                if (bluetoothAdapter.isDiscovering()) {
                    bluetoothAdapter.cancelDiscovery();
                }

                socket =
                        device.createRfcommSocketToServiceRecord(APP_UUID);

                socket.connect();

                bluetoothSocket = socket;

                setStatus("Device Connected!");

                startReader(socket);

            } catch (Exception e) {

                try {
                    if (socket != null) {
                        socket.close();
                    }
                } catch (Exception ignored) {
                }

                setStatus(
                        "Connection failed. Check pairing and try again."
                );
            }

        }).start();
    }

    private void startReader(BluetoothSocket socket) {

        if (readerRunning) {
            return;
        }

        readerRunning = true;

        new Thread(() -> {

            try {

                DataInputStream input =
                        new DataInputStream(socket.getInputStream());

                while (socket.isConnected()) {

                    int type = input.readInt();

                    if (type == TYPE_MESSAGE) {

                        String message = input.readUTF();

                        runOnUiThread(() ->
                                tvMessages.append("\nOther device: " + message)
                        );

                    } else if (type == TYPE_FILE) {

                        String fileName = input.readUTF();
                        long fileSize = input.readLong();

                        receiveFile(input, fileName, fileSize);
                    }
                }

            } catch (Exception e) {

                setStatus("Connection closed");

            } finally {

                readerRunning = false;
            }

        }).start();
    }

    private void sendMessage() {

        BluetoothSocket currentSocket = bluetoothSocket;

        if (currentSocket == null || !currentSocket.isConnected()) {

            Toast.makeText(
                    this,
                    "Connect to a device first",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        String message = etMessage.getText().toString().trim();

        if (message.isEmpty()) {
            return;
        }

        new Thread(() -> {

            try {

                synchronized (outputLock) {

                    DataOutputStream output =
                            new DataOutputStream(
                                    currentSocket.getOutputStream()
                            );

                    output.writeInt(TYPE_MESSAGE);
                    output.writeUTF(message);
                    output.flush();
                }

                runOnUiThread(() -> {
                    tvMessages.append("\nMe: " + message);
                    etMessage.setText("");
                });

            } catch (Exception e) {
                setStatus("Could not send message");
            }

        }).start();
    }

    private void chooseFile() {

        if (bluetoothSocket == null ||
                !bluetoothSocket.isConnected()) {

            Toast.makeText(
                    this,
                    "Connect to a device first",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.setType("*/*");
        intent.addCategory(Intent.CATEGORY_OPENABLE);

        startActivityForResult(intent, REQUEST_FILE);
    }

    @Override
    protected void onActivityResult(
            int requestCode,
            int resultCode,
            Intent data) {

        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == REQUEST_ENABLE_BT) {
            updateBluetoothStatus();
            return;
        }

        if (requestCode == REQUEST_FILE &&
                resultCode == RESULT_OK &&
                data != null) {

            Uri uri = data.getData();

            if (uri != null) {
                sendFile(uri);
            }
        }
    }

    private void sendFile(Uri uri) {

        BluetoothSocket currentSocket = bluetoothSocket;

        if (currentSocket == null || !currentSocket.isConnected()) {
            setStatus("Connect to a device first");
            return;
        }

        new Thread(() -> {

            File temporaryFile = null;

            try {

                String fileName = getFileName(uri);

                temporaryFile = File.createTempFile(
                        "bluetooth_file_",
                        ".tmp",
                        getCacheDir()
                );

                InputStream source =
                        getContentResolver().openInputStream(uri);

                if (source == null) {
                    throw new Exception("Cannot open selected file");
                }

                FileOutputStream tempOutput =
                        new FileOutputStream(temporaryFile);

                byte[] buffer = new byte[8192];
                int bytesRead;

                while ((bytesRead = source.read(buffer)) != -1) {
                    tempOutput.write(buffer, 0, bytesRead);
                }

                source.close();
                tempOutput.close();

                long fileSize = temporaryFile.length();

                synchronized (outputLock) {

                    DataOutputStream output =
                            new DataOutputStream(
                                    currentSocket.getOutputStream()
                            );

                    output.writeInt(TYPE_FILE);
                    output.writeUTF(fileName);
                    output.writeLong(fileSize);

                    FileInputStream fileInput =
                            new FileInputStream(temporaryFile);

                    while ((bytesRead = fileInput.read(buffer)) != -1) {
                        output.write(buffer, 0, bytesRead);
                    }

                    fileInput.close();
                    output.flush();
                }

                runOnUiThread(() -> {

                    tvFileInfo.setText("File sent: " + fileName);

                    Toast.makeText(
                            this,
                            "File sent successfully",
                            Toast.LENGTH_LONG
                    ).show();
                });

            } catch (Exception e) {

                setStatus("File transfer failed");

            } finally {

                if (temporaryFile != null) {
                    temporaryFile.delete();
                }
            }

        }).start();
    }

    private String getFileName(Uri uri) {

        String result = "received_file";

        Cursor cursor = getContentResolver().query(
                uri,
                null,
                null,
                null,
                null
        );

        if (cursor != null) {

            try {

                if (cursor.moveToFirst()) {

                    int index = cursor.getColumnIndex(
                            OpenableColumns.DISPLAY_NAME
                    );

                    if (index >= 0) {
                        result = cursor.getString(index);
                    }
                }

            } finally {
                cursor.close();
            }
        }

        return result;
    }

    private void receiveFile(
            DataInputStream input,
            String fileName,
            long fileSize) throws Exception {

        if (fileSize < 0) {
            throw new Exception("Invalid file size");
        }

        File directory = new File(
                getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS),
                "BluetoothReceived"
        );

        if (!directory.exists() && !directory.mkdirs()) {
            throw new Exception("Cannot create receiving folder");
        }

        String safeName = new File(fileName).getName();

        safeName = safeName.replace("/", "_")
                .replace("\\", "_");

        if (safeName.isEmpty()) {
            safeName = "received_file";
        }

        File destination = new File(directory, safeName);

        if (destination.exists()) {

            String name = safeName;
            String extension = "";

            int dot = safeName.lastIndexOf('.');

            if (dot > 0) {
                name = safeName.substring(0, dot);
                extension = safeName.substring(dot);
            }

            destination = new File(
                    directory,
                    name + "_" + System.currentTimeMillis() + extension
            );
        }

        try (FileOutputStream output = new FileOutputStream(destination)) {

            byte[] buffer = new byte[8192];
            long remaining = fileSize;

            while (remaining > 0) {

                int bytesRead = input.read(
                        buffer,
                        0,
                        (int) Math.min(buffer.length, remaining)
                );

                if (bytesRead == -1) {
                    throw new Exception("File transfer interrupted");
                }

                output.write(buffer, 0, bytesRead);
                remaining -= bytesRead;
            }
        }

        File finalDestination = destination;

        runOnUiThread(() -> {

            tvFileInfo.setText(
                    "Received: " + finalDestination.getName() + "  (tap to open)"
            );
            tvFileInfo.setOnClickListener(v -> openReceivedFile(finalDestination));

            tvMessages.append(
                    "\nFile received: " + finalDestination.getName()
            );

            if (!isFinishing() && !isDestroyed()) {
                new android.app.AlertDialog.Builder(this)
                        .setTitle("File received")
                        .setMessage(finalDestination.getName())
                        .setPositiveButton("Open",
                                (dialog, which) -> openReceivedFile(finalDestination))
                        .setNegativeButton("Later", null)
                        .show();
            }
        });
    }

    private void openReceivedFile(File file) {

        try {
            Uri uri = androidx.core.content.FileProvider.getUriForFile(
                    this,
                    getPackageName() + ".provider",
                    file
            );

            String name = file.getName();
            String extension = name.substring(name.lastIndexOf('.') + 1)
                    .toLowerCase(java.util.Locale.ROOT);

            String mimeType = android.webkit.MimeTypeMap.getSingleton()
                    .getMimeTypeFromExtension(extension);

            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(uri, mimeType != null ? mimeType : "*/*");
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

            startActivity(intent);

        } catch (Exception e) {
            Toast.makeText(
                    this,
                    "No application found to open this file",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    private void disconnect() {

        try {

            readerRunning = false;

            if (bluetoothSocket != null) {
                bluetoothSocket.close();
                bluetoothSocket = null;
            }

            if (serverSocket != null) {
                serverSocket.close();
                serverSocket = null;
            }

            setStatus("Disconnected");

        } catch (Exception e) {
            setStatus("Could not disconnect");
        }
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (bluetoothAdapter != null && hasPermissions()) {
            updateBluetoothStatus();
        }
    }

    @SuppressLint("MissingPermission")
    @Override
    protected void onDestroy() {
        super.onDestroy();

        try {

            if (bluetoothAdapter != null && hasPermissions()) {

                if (bluetoothAdapter.isDiscovering()) {
                    bluetoothAdapter.cancelDiscovery();
                }
            }

            if (receiverRegistered) {
                unregisterReceiver(bluetoothReceiver);
                receiverRegistered = false;
            }

            if (bluetoothSocket != null) {
                bluetoothSocket.close();
                bluetoothSocket = null;
            }

            if (serverSocket != null) {
                serverSocket.close();
                serverSocket = null;
            }

        } catch (Exception ignored) {
        }
    }
}

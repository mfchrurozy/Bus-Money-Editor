package com.rgstudio.busmoneyeditor;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import com.rgstudio.busmoneyeditor.managers.*;
import java.math.BigInteger;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private TextView tvSaldoDisplay, tvStatusInfo;
    private EditText etSaldoInput;
    private FileAccessManager.AccessMode currentMode = FileAccessManager.AccessMode.NONE;
    private String currentJsonString = null;

    @SuppressLint("SetTextI18n")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tvSaldoDisplay = findViewById(R.id.tv_saldo_display);
        tvStatusInfo = findViewById(R.id.tv_status_info);
        etSaldoInput = findViewById(R.id.et_saldo_input);

        setupButtons();
        
        // Cek intent saat aplikasi pertama dibuka (dari ZArchiver)
        handleIntent(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        handleIntent(intent);
    }

    private void handleIntent(Intent intent) {
        if (intent == null) return;
        
        String action = intent.getAction();
        Uri data = intent.getData();
        
        // Jika dibuka dari ZArchiver (ACTION_VIEW)
        if (Intent.ACTION_VIEW.equals(action) && data != null) {
            processFileFromZArchiver(data);
        } 
        // Jika tidak ada intent khusus, cek mode root
        else {
            autoDetectAccess();
        }
    }

    private void processFileFromZArchiver(Uri fileUri) {
        FileAccessManager.setFileUri(fileUri);
        currentMode = FileAccessManager.AccessMode.ZARCHIVER;
        
        updateStatus("File dibuka dari ZArchiver");
        readBalance();
    }

    private void setupButtons() {
        findViewById(R.id.btn_baca_saldo).setOnClickListener(v -> readBalance());

        findViewById(R.id.btn_simpan_uang).setOnClickListener(v -> {
            String input = etSaldoInput.getText().toString().trim();
            if (input.isEmpty()) {
                showToast("Masukkan nominal!");
                return;
            }
            try {
                saveBalance(new BigInteger(input));
            } catch (NumberFormatException e) {
                showToast("Format angka salah!");
            }
        });

        findViewById(R.id.btn_backup_save).setOnClickListener(v -> manualBackup());
        findViewById(R.id.btn_restore_backup).setOnClickListener(v -> showRestoreDialog());

        findViewById(R.id.btn_hubungkan_shizuku).setOnClickListener(v -> {
            if (RootManager.isRootAvailable()) {
                currentMode = FileAccessManager.AccessMode.ROOT;
                updateStatus("Mode: Root");
                readBalance();
            } else {
                showToast("Buka file busco_save.json dari ZArchiver menggunakan 'Buka Dengan'");
            }
        });
    }

    private void autoDetectAccess() {
        currentMode = FileAccessManager.detectBestMode(this);
        
        if (currentMode == FileAccessManager.AccessMode.ROOT) {
            updateStatus("Save terbaca • Mode Root");
            readBalance();
        } else if (currentMode == FileAccessManager.AccessMode.ZARCHIVER) {
            // Jangan auto read lagi jika sudah dibaca via intent, kecuali force
            if (tvSaldoDisplay.getText().toString().equals("Rp 0")) {
                 readBalance();
            }
        } else {
            updateStatus("Buka file dari ZArchiver (Klik kanan file > Buka Dengan)");
        }
    }

    @SuppressLint("SetTextI18n")
    private void readBalance() {
        try {
            if (currentMode == FileAccessManager.AccessMode.NONE) {
                updateStatus("File belum dipilih.");
                return;
            }

            currentJsonString = FileAccessManager.readSaveFile(this, currentMode);
            BigInteger money = JsonManager.readMoney(currentJsonString);

            String formatted = NumberFormat.getCurrencyInstance(new Locale("id", "ID")).format(money);
            tvSaldoDisplay.setText(formatted);
            etSaldoInput.setText(money.toString());

            String modeName = (currentMode == FileAccessManager.AccessMode.ROOT) ? "Root" : "ZArchiver";
            updateStatus("Save terbaca • Mode " + modeName);
            
        } catch (Exception e) {
            updateStatus("Gagal: " + e.getMessage());
            tvSaldoDisplay.setText("Rp 0");
        }
    }

    private void saveBalance(BigInteger newMoney) {
        if (currentJsonString == null) {
            showToast("Baca saldo terlebih dahulu!");
            return;
        }

        new AlertDialog.Builder(this)
            .setTitle("Konfirmasi Simpan")
            .setMessage("Pastikan game Bus Company Manager sedang DITUTUP.\n\nSimpan perubahan saldo?")
            .setPositiveButton("Ya, Simpan", (d, w) -> {
                try {
                    BackupManager.createBackup(this, currentJsonString);
                    String newJson = JsonManager.updateMoney(currentJsonString, newMoney);
                    FileAccessManager.writeSaveFile(this, currentMode, newJson);
                    currentJsonString = newJson;
                    readBalance();
                    showToast("Berhasil disimpan!");
                } catch (Exception e) {
                    updateStatus("Gagal simpan: " + e.getMessage());
                }
            })
            .setNegativeButton("Batal", null)
            .show();
    }

    private void manualBackup() {
        if (currentJsonString == null) {
            showToast("Baca saldo terlebih dahulu!");
            return;
        }
        try {
            BackupManager.createBackup(this, currentJsonString);
            updateStatus("Backup berhasil dibuat.");
            showToast("Backup tersimpan!");
        } catch (Exception e) {
            showToast("Gagal backup: " + e.getMessage());
        }
    }

    private void showRestoreDialog() {
        List<String> backups = BackupManager.getBackupList(this);
        if (backups.isEmpty()) {
            showToast("Tidak ada backup ditemukan.");
            return;
        }

        String[] items = backups.toArray(new String[0]);
        new AlertDialog.Builder(this)
            .setTitle("Pilih Backup")
            .setItems(items, (d, w) -> {
                String selected = items[w];
                new AlertDialog.Builder(this)
                    .setTitle("Konfirmasi Restore")
                    .setMessage("Pulihkan dari " + selected + "?")
                    .setPositiveButton("Ya", (d2, w2) -> {
                        try {
                            String backupJson = BackupManager.readBackup(this, selected);
                            new org.json.JSONObject(backupJson);
                            FileAccessManager.writeSaveFile(this, currentMode, backupJson);
                            currentJsonString = backupJson;
                            updateStatus("Backup dipulihkan.");
                            showToast("Restore berhasil!");
                            readBalance();
                        } catch (Exception e) {
                            updateStatus("Gagal restore: " + e.getMessage());
                        }
                    })
                    .setNegativeButton("Batal", null)
                    .show();
            })
            .show();
    }

    private void updateStatus(String msg) {
        tvStatusInfo.setText(msg);
    }

    private void showToast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }
}
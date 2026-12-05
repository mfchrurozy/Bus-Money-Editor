package com.rgstudio.busmoneyeditor.managers;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.Settings;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;

public class DirectAccessManager {

    public static boolean hasPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            return Environment.isExternalStorageManager();
        }
        return true;
    }

    public static void requestPermission(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Intent intent = new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION);
            intent.setData(Uri.parse("package:" + context.getPackageName()));
            context.startActivity(intent);
        }
    }

    public static String readFile(String absolutePath) throws Exception {
        if (!hasPermission()) {
            throw new Exception("Izin 'Akses Semua File' belum diberikan.");
        }
        
        File file = new File(absolutePath);
        if (!file.exists()) {
            throw new Exception("File save tidak ditemukan di:\n" + absolutePath + "\n\nPastikan game sudah dijalankan minimal 1 kali.");
        }
        
        FileInputStream fis = new FileInputStream(file);
        byte[] bytes = new byte[(int) file.length()];
        fis.read(bytes);
        fis.close();
        return new String(bytes, StandardCharsets.UTF_8);
    }

    public static void writeFile(String absolutePath, String content) throws Exception {
        if (!hasPermission()) {
            throw new Exception("Izin 'Akses Semua File' belum diberikan.");
        }
        
        File file = new File(absolutePath);
        if (!file.exists()) {
            throw new Exception("File save tidak ditemukan.");
        }
        
        // Coba tulis langsung dengan FileOutputStream
        try {
            FileOutputStream fos = new FileOutputStream(file);
            fos.write(content.getBytes(StandardCharsets.UTF_8));
            fos.flush();
            fos.close();
        } catch (Exception e) {
            throw new Exception("Android memblokir akses tulis. Gunakan Shizuku atau Root.");
        }
    }
}
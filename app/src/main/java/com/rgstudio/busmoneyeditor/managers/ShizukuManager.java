package com.rgstudio.busmoneyeditor.managers;

import android.content.Context;
import android.content.pm.PackageManager;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.lang.reflect.Method;
import rikka.shizuku.Shizuku;

public class ShizukuManager {

    public static boolean isShizukuInstalled(Context context) {
        try {
            context.getPackageManager().getPackageInfo("moe.shizuku.privileged.api", 0);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    public static boolean isShizukuActive() {
        try {
            return Shizuku.pingBinder() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED;
        } catch (Exception e) {
            return false;
        }
    }

    public static void requestPermission(int requestCode) {
        try {
            Shizuku.requestPermission(requestCode);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * Jalankan command shell via Shizuku menggunakan reflection
     */
    private static String executeCommand(String[] command) throws Exception {
        if (!isShizukuActive()) {
            throw new Exception("Shizuku belum aktif atau belum diizinkan.");
        }

        try {
            // Cari method newProcess di class Shizuku
            Method method = Shizuku.class.getMethod("newProcess", 
                String[].class, String[].class, String.class);
            method.setAccessible(true);
            
            // Panggil method (static method, jadi null untuk instance)
            Object process = method.invoke(null, command, null, null);
            
            // Ambil InputStream dari process
            Method getInputStream = process.getClass().getMethod("getInputStream");
            BufferedReader reader = new BufferedReader(
                new InputStreamReader((java.io.InputStream) getInputStream.invoke(process)));
            
            StringBuilder output = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                output.append(line).append("\n");
            }
            reader.close();
            
            // Tunggu process selesai
            Method waitFor = process.getClass().getMethod("waitFor");
            int exitCode = (int) waitFor.invoke(process);
            
            if (exitCode != 0) {
                throw new Exception("Command failed with exit code: " + exitCode);
            }
            
            return output.toString();
        } catch (Exception e) {
            throw new Exception("Shizuku command failed: " + e.getMessage());
        }
    }

    /**
     * Baca file menggunakan Shizuku (copy ke temp, baca, hapus temp)
     */
    public static String readFileViaShizuku(String filePath) throws Exception {
        String tempPath = "/data/local/tmp/busco_temp.json";
        
        // Copy file dari Android/data ke temp folder
        executeCommand(new String[]{"cp", filePath, tempPath});
        executeCommand(new String[]{"chmod", "644", tempPath});
        
        // Baca file temp (sekarang bisa diakses)
        Process process = Runtime.getRuntime().exec(new String[]{"cat", tempPath});
        BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
        StringBuilder output = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) {
            output.append(line);
        }
        reader.close();
        process.waitFor();
        
        // Hapus temp file
        executeCommand(new String[]{"rm", tempPath});
        
        return output.toString();
    }

    /**
     * Tulis file menggunakan Shizuku (tulis ke temp, copy ke Android/data)
     */
    public static void writeFileViaShizuku(String filePath, String content) throws Exception {
        String tempPath = "/data/local/tmp/busco_temp.json";
        
        // Tulis content ke temp file dulu
        Process process = Runtime.getRuntime().exec(new String[]{"sh", "-c", 
            "echo '" + content.replace("'", "'\\''") + "' > " + tempPath});
        process.waitFor();
        
        // Copy dari temp ke Android/data
        executeCommand(new String[]{"cp", tempPath, filePath});
        executeCommand(new String[]{"chmod", "644", filePath});
        
        // Hapus temp file
        executeCommand(new String[]{"rm", tempPath});
    }
}
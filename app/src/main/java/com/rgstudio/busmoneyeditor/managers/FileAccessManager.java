package com.rgstudio.busmoneyeditor.managers;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;
import java.io.*;
import java.nio.charset.StandardCharsets;

public class FileAccessManager {

    public enum AccessMode { ROOT, ZARCHIVER, NONE }
    
    private static Uri fileUri = null;

    public static void setFileUri(Uri uri) { 
        fileUri = uri; 
    }

    public static Uri getFileUri() {
        return fileUri;
    }

    public static AccessMode detectBestMode(Context context) {
        if (RootManager.isRootAvailable()) return AccessMode.ROOT;
        if (fileUri != null) return AccessMode.ZARCHIVER;
        return AccessMode.NONE;
    }

    public static String readSaveFile(Context context, AccessMode mode) throws Exception {
        switch (mode) {
            case ROOT: 
                return RootManager.readFileAsRoot(SaveConstants.ABSOLUTE_PATH);
            case ZARCHIVER: 
                return readViaUri(context);
            default: 
                throw new Exception("Mode tidak valid.");
        }
    }

    public static void writeSaveFile(Context context, AccessMode mode, String content) throws Exception {
        switch (mode) {
            case ROOT: 
                RootManager.writeFileAsRoot(SaveConstants.ABSOLUTE_PATH, content); 
                break;
            case ZARCHIVER: 
                writeViaUri(context, content); 
                break;
            default: 
                throw new Exception("Mode tidak valid.");
        }
    }

    // --- ZARCHIVER URI IMPLEMENTATION ---
    private static String readViaUri(Context context) throws Exception {
        if (fileUri == null) throw new Exception("File belum dipilih.");
        
        InputStream is = context.getContentResolver().openInputStream(fileUri);
        if (is == null) throw new Exception("Gagal membuka file.");
        
        BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder();
        String line; 
        while ((line = reader.readLine()) != null) sb.append(line);
        reader.close(); 
        return sb.toString();
    }

    private static void writeViaUri(Context context, String content) throws Exception {
        if (fileUri == null) throw new Exception("File belum dipilih.");
        
        // 1. Coba ambil izin persisten (Sering gagal di ZArchiver, tapi tidak apa-apa)
        try {
            context.getContentResolver().takePersistableUriPermission(fileUri, 
                Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
        } catch (Exception e) {
            // Abaikan error ini. Izin sementara dari ZArchiver biasanya masih cukup untuk menulis sekali.
        }
        
        // 2. Langsung coba tulis file
        OutputStream os = null;
        try {
            // "rwt" artinya Read, Write, Truncate (timpa isi lama)
            os = context.getContentResolver().openOutputStream(fileUri, "rwt");
            if (os == null) {
                throw new Exception("Gagal membuka file untuk ditulis. Pastikan file tidak sedang dibuka di aplikasi lain.");
            }
            
            os.write(content.getBytes(StandardCharsets.UTF_8));
            os.flush();
            
        } catch (Exception e) {
            throw new Exception("Gagal menulis: " + e.getMessage());
        } finally {
            if (os != null) {
                try { os.close(); } catch (Exception e) {}
            }
        }
    }
}
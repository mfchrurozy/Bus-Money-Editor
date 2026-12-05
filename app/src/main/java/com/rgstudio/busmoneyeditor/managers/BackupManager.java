package com.rgstudio.busmoneyeditor.managers;

import android.content.Context;
import java.io.File;
import java.io.FileWriter;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class BackupManager {

    private static final String BACKUP_DIR = "BusMoneyBackups";

    public static File getBackupDir(Context context) {
        File dir = new File(context.getExternalFilesDir(null), BACKUP_DIR);
        if (!dir.exists()) dir.mkdirs();
        return dir;
    }

    public static void createBackup(Context context, String jsonContent) throws Exception {
        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
        String fileName = "busco_save_BACKUP_" + timeStamp + ".json";
        File backupFile = new File(getBackupDir(context), fileName);

        FileWriter writer = new FileWriter(backupFile);
        writer.write(jsonContent);
        writer.close();
    }

    public static List<String> getBackupList(Context context) {
        List<String> backups = new ArrayList<>();
        File dir = getBackupDir(context);
        if (dir.exists()) {
            File[] files = dir.listFiles();
            if (files != null) {
                for (File f : files) {
                    backups.add(f.getName());
                }
            }
        }
        return backups;
    }
    
    public static String readBackup(Context context, String fileName) throws Exception {
        File file = new File(getBackupDir(context), fileName);
        byte[] bytes = java.nio.file.Files.readAllBytes(file.toPath());
        return new String(bytes);
    }
}
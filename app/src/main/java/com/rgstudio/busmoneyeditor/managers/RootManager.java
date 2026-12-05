package com.rgstudio.busmoneyeditor.managers;

import java.io.BufferedReader;
import java.io.DataOutputStream;
import java.io.InputStreamReader;

public class RootManager {

    public static boolean isRootAvailable() {
        try {
            Process process = Runtime.getRuntime().exec("su -c id");
            BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
            String line = reader.readLine();
            return line != null && line.contains("uid=0");
        } catch (Exception e) {
            return false;
        }
    }

    public static String readFileAsRoot(String filePath) throws Exception {
        Process process = Runtime.getRuntime().exec("su");
        DataOutputStream os = new DataOutputStream(process.getOutputStream());
        os.writeBytes("cat \"" + filePath + "\"\n");
        os.writeBytes("exit\n");
        os.flush();

        BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
        StringBuilder output = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) {
            output.append(line).append("\n");
        }
        
        int exitCode = process.waitFor();
        if (exitCode != 0) throw new Exception("Root read failed with code " + exitCode);
        return output.toString();
    }

    public static void writeFileAsRoot(String filePath, String content) throws Exception {
        // Menggunakan temporary file untuk keamanan atomik
        String tempPath = filePath + ".tmp";
        
        Process process = Runtime.getRuntime().exec("su");
        DataOutputStream os = new DataOutputStream(process.getOutputStream());
        
        // Escape konten untuk echo shell (basic escaping)
        String escapedContent = content.replace("'", "'\\''");
        
        os.writeBytes("echo '" + escapedContent + "' > \"" + tempPath + "\"\n");
        os.writeBytes("mv \"" + tempPath + "\" \"" + filePath + "\"\n"); // Atomic replace
        os.writeBytes("chmod 660 \"" + filePath + "\"\n");
        os.writeBytes("chown $(stat -c '%U:%G' \"" + filePath + "\") \"" + filePath + "\" 2>/dev/null || true\n");
        os.writeBytes("exit\n");
        os.flush();

        int exitCode = process.waitFor();
        if (exitCode != 0) throw new Exception("Root write failed with code " + exitCode);
    }
}
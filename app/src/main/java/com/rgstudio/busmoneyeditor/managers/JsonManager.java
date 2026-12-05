package com.rgstudio.busmoneyeditor.managers;

import org.json.JSONObject;
import java.math.BigInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class JsonManager {

    public static BigInteger readMoney(String jsonString) throws Exception {
        if (jsonString == null || jsonString.trim().isEmpty()) throw new Exception("File kosong");
        
        // Gunakan Regex untuk keamanan maksimal terhadap format angka besar
        Pattern pattern = Pattern.compile("\"" + SaveConstants.KEY_MONEY + "\"\\s*:\\s*(-?\\d+)");
        Matcher matcher = pattern.matcher(jsonString);
        if (matcher.find()) {
            return new BigInteger(matcher.group(1));
        }
        throw new Exception("Key 'cash' tidak ditemukan!");
    }

    public static String updateMoney(String jsonString, BigInteger newMoney) throws Exception {
        if (jsonString == null) throw new Exception("Data JSON null");
        
        String regex = "(\"" + SaveConstants.KEY_MONEY + "\"\\s*:\\s*)(-?\\d+)";
        Pattern pattern = Pattern.compile(regex);
        Matcher matcher = pattern.matcher(jsonString);

        if (matcher.find()) {
            String updatedJson = matcher.replaceFirst(matcher.group(1) + newMoney.toString());
            // Validasi cepat
            new JSONObject(updatedJson); 
            return updatedJson;
        }
        throw new Exception("Gagal update saldo.");
    }
}
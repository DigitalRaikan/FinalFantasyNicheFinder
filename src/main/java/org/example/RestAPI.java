package org.example;

import com.google.gson.*;

import javax.net.ssl.*;
import java.io.*;
import java.net.*;
import java.util.concurrent.atomic.*;

public class RestAPI {

    public static JsonObject getRequest(URL url, AtomicInteger atomicInteger) throws IOException {
        HttpsURLConnection con = (HttpsURLConnection) url.openConnection();
        // optional request header
        con.setConnectTimeout(20_000);
        con.setReadTimeout(60_000);
        con.setRequestProperty("User-Agent", "Mozilla/5.0");
        con.setRequestProperty("X-Api-Key", "5221d53d-5f76-4646-9b45-557b51a0eca7");
        int responseCode = con.getResponseCode();
        atomicInteger.set(responseCode);
        System.out.println("Response code: " + responseCode);
        try{
            return (JsonObject) JsonParser.parseReader(new InputStreamReader(con.getInputStream()));
        } catch (Exception e){
            return new JsonObject();
        }
    }
}

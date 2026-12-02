package edu.comp1786.events;

import android.content.Context;
import android.net.*;
import org.json.JSONObject;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.io.*;

public final class CloudSync {
    private CloudSync() { }
    public static void upload(Context context,String base,String token,String source,JSONObject snapshot) throws Exception {
        ConnectivityManager manager=(ConnectivityManager)context.getSystemService(Context.CONNECTIVITY_SERVICE);
        NetworkCapabilities capabilities=manager.getNetworkCapabilities(manager.getActiveNetwork());
        if(capabilities==null || !capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) throw new IOException("No network connection. Your data remains saved locally.");
        if(FirebaseConfig.isDatabase(base)){FirebaseSync.upload(context,base,token,source,snapshot);return;}
        URI uri=URI.create(base.replaceAll("/+$","")+"/sources/"+source);
        boolean emulator="10.0.2.2".equals(uri.getHost());
        if(!"https".equals(uri.getScheme()) && !(emulator && "http".equals(uri.getScheme()))) throw new IOException("Use HTTPS for a cloud server, or http://10.0.2.2:8080 for the Android emulator.");
        HttpURLConnection connection=(HttpURLConnection)uri.toURL().openConnection();
        try {
            connection.setRequestMethod("PUT"); connection.setInstanceFollowRedirects(false);
            connection.setConnectTimeout(15000); connection.setReadTimeout(20000); connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type","application/json"); connection.setRequestProperty("Authorization","Bearer "+token);
            try(OutputStream output=connection.getOutputStream()) { output.write(snapshot.toString().getBytes(StandardCharsets.UTF_8)); }
            int status=connection.getResponseCode();
            if(status<200 || status>=300) throw new IOException("Upload failed (HTTP "+status+"). Check the server address and token; retry after correcting them.");
        } finally { connection.disconnect(); }
    }
}

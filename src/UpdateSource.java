package de.fridaprint.atelier;

import java.io.*;
import java.net.*;
import java.security.*;
import java.util.Locale;
import javax.net.ssl.HttpsURLConnection;

/** Public, stable releases only. No account or authentication is needed. */
final class UpdateSource {
    private static final String BASE = "https://github.com/miri2577/FridaPrint/releases/";
    static final String MANIFEST = BASE + "latest/download/version.json";
    private static final String VERSION = "[0-9]{1,6}(?:[.][0-9]{1,6}){1,2}";

    static class Missing extends IOException { private static final long serialVersionUID=1L; }

    static String apkUrl(String name) throws IOException {
        if (!name.matches(VERSION)) throw new IOException("Ungültige Versionsnummer");
        return BASE + "download/v" + name + "/FridaPrint.apk";
    }

    /** The only valid GitHub hop is the same asset at the resolved release tag.
     * GitHub redirects the actual bytes to a temporary signed CDN address. */
    static URI redirect(URI from, String location, String asset) throws IOException {
        if (location == null || location.isEmpty()) throw new IOException("Fehlendes Ziel");
        URI to;
        try {
            to = from.resolve(new URI(location));
        } catch (IllegalArgumentException | URISyntaxException e) {
            throw new IOException("Ungültiges Ziel", e);
        }
        if (!"https".equals(to.getScheme()) || to.getRawUserInfo() != null ||
            to.getRawFragment() != null || to.getPort() != -1) throw new IOException("Unsichere Weiterleitung");
        String host=to.getHost();
        if ("github.com".equals(host) && MANIFEST.equals(from.toString()) &&
            "version.json".equals(asset) && to.toString().startsWith(BASE+"download/v") &&
            to.toString().substring((BASE+"download/v").length()).matches(VERSION+"/version[.]json")) return to;
        if ("release-assets.githubusercontent.com".equals(host) ||
            "objects.githubusercontent.com".equals(host) ||
            "github-releases.githubusercontent.com".equals(host)) return to;
        throw new IOException("Kein GitHub-Release");
    }

    static String hex(byte[] bytes) {
        StringBuilder text=new StringBuilder();
        for(byte b:bytes) text.append(String.format(Locale.ROOT,"%02x",b&255));
        return text.toString();
    }

    static String copy(InputStream in,OutputStream out,int limit) throws IOException {
        MessageDigest digest;
        try { digest=MessageDigest.getInstance("SHA-256"); }
        catch(NoSuchAlgorithmException e){ throw new IOException(e); }
        byte[] buf=new byte[32768];
        int n;
        while((n=in.read(buf))!=-1) {
            if((limit-=n)<0) throw new IOException("Datei zu groß");
            digest.update(buf,0,n);
            out.write(buf,0,n);
        }
        return hex(digest.digest());
    }

    static String get(String version, OutputStream out) throws IOException {
        boolean index=version==null;
        String asset=index?"version.json":"FridaPrint.apk";
        URI target=URI.create(index?MANIFEST:apkUrl(version));
        int limit=index?65536:48*1024*1024;
        for(int hops=0;hops<5;hops++){
            HttpsURLConnection http=(HttpsURLConnection)target.toURL().openConnection();
            try{
                http.setConnectTimeout(12000);
                http.setReadTimeout(18000);
                http.setInstanceFollowRedirects(false);
                http.setUseCaches(false);
                http.setRequestProperty("User-Agent","FridaPrint-Android");
                http.setRequestProperty("Accept-Encoding","identity");
                http.setRequestProperty("Cache-Control","no-cache");
                int code=http.getResponseCode();
                if(code==301 || code==302 || code==307 || code==308 || code==303){
                    target=redirect(target,http.getHeaderField("Location"),asset);
                    continue;
                }
                if(code==404) throw new Missing();
                if(code!=200 || http.getContentLengthLong()>limit) throw new IOException("GitHub HTTP "+code);
                try(InputStream in=http.getInputStream()){ return copy(in,out,limit); }
            }finally{ http.disconnect(); }
        }
        throw new IOException("Zu viele Weiterleitungen");
    }
}

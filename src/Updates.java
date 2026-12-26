package de.fridaprint.atelier;

import android.app.AlertDialog;
import android.content.Context;
import android.content.pm.*;
import java.io.*;
import java.util.Arrays;
import java.util.concurrent.ExecutorService;
import org.json.JSONObject;

final class Updates {
    private static final String TITLE="GitHub-Updates";
    private final Atelier app;
    private final ExecutorService queue;
    private AlertDialog progress;

    Updates(Atelier app,ExecutorService queue){
        this.app=app;
        this.queue=queue;
    }

    void open(){
        String name;
        try { name=installed().versionName; }
        catch(PackageManager.NameNotFoundException e){ return; }
        new AlertDialog.Builder(app).setTitle(TITLE)
            .setMessage("Frida Print "+name+"\n\nFür Erwachsene. Auf GitHub nach einer neuen Version suchen? Deine Fotos und Vorlagen bleiben auf dem Gerät.\n\nQuelle · miri2577/FridaPrint")
            .setNegativeButton("Zurück",null)
            .setPositiveButton("Prüfen",(d,w)->{
                busy("Suche auf GitHub …");
                queue.execute(this::check);
            }).show();
    }

    static void migrate(Atelier app){
        // Discard the optional URL saved by version 1.0, including any private sharing link.
        app.getSharedPreferences("updates",Context.MODE_PRIVATE).edit().remove("url").apply();
    }

    private void busy(String text){
        progress=new AlertDialog.Builder(app).setTitle(TITLE).setMessage(text).setCancelable(false).show();
    }
    private void finish(Runnable action){
        app.runOnUiThread(()->{
            if(!app.isDestroyed()&&!app.isFinishing()){
                progress.dismiss();
                action.run();
            }
        });
    }
    private void message(String text){
        finish(()->new AlertDialog.Builder(app).setTitle(TITLE).setMessage(text).setPositiveButton("OK",null).show());
    }
    private PackageInfo installed() throws PackageManager.NameNotFoundException {
        return app.getPackageManager().getPackageInfo(app.getPackageName(),PackageManager.GET_SIGNING_CERTIFICATES);
    }
    private void check(){
        try{
            ByteArrayOutputStream buf=new ByteArrayOutputStream();
            UpdateSource.get(null,buf);
            JSONObject json=new JSONObject(buf.toString("UTF-8"));
            long code=json.getLong("versionCode");
            String name=json.getString("versionName");
            String sum=json.getString("sha256");
            if(!app.getPackageName().equals(json.getString("packageName")) || code<1 || code>2100000000L ||
               !UpdateSource.apkUrl(name).equals(json.getString("apkUrl")) || !sum.matches("[0-9a-f]{64}")){
                throw new IOException();
            }
            PackageInfo now=installed();
            if(code<=now.getLongVersionCode()){
                message("Frida Print "+now.versionName+" ist aktuell.");
                return;
            }
            finish(()->new AlertDialog.Builder(app).setTitle("Neue Version verfügbar")
                .setMessage("Frida Print "+name+" von GitHub laden und prüfen? Anschließend speicherst du die APK und öffnest sie zur Installation.")
                .setNegativeButton("Später",null)
                .setPositiveButton("Laden",(d,w)->{
                    busy("Lade und prüfe Frida Print …");
                    queue.execute(()->download(name,sum,code));
                }).show());
        }catch(UpdateSource.Missing e){
            message("Auf GitHub ist noch keine öffentliche Update-Datei verfügbar. Du kannst Frida Print weiter benutzen.");
        }catch(Exception e){
            message("Die Update-Datei konnte nicht geprüft werden. Prüfe deine Internetverbindung und versuche es später erneut.");
        }
    }

    private void download(String name,String hash,long code){
        File file=new File(app.getCacheDir(),"Frida-Print-"+name+".apk");
        try{
            String got;
            try(FileOutputStream out=new FileOutputStream(file)){ got=UpdateSource.get(name,out); }
            if(!hash.equals(got)) throw new IOException();
            PackageInfo next=app.getPackageManager().getPackageArchiveInfo(file.getPath(),PackageManager.GET_SIGNING_CERTIFICATES);
            PackageInfo now=installed();
            if(next==null || !now.packageName.equals(next.packageName) || !name.equals(next.versionName) ||
               next.getLongVersionCode()!=code || code<=now.getLongVersionCode() || next.signingInfo==null ||
               now.signingInfo==null || now.signingInfo.getApkContentsSigners().length!=1 ||
               !Arrays.equals(now.signingInfo.getApkContentsSigners(),next.signingInfo.getApkContentsSigners())){
                throw new IOException();
            }
            finish(()->app.save(file,".apk"));
        }catch(Exception e){
            file.delete();
            message("Update abgebrochen. Download, Version, Prüfsumme oder Signatur nicht bestätigt.");
        }
    }
}

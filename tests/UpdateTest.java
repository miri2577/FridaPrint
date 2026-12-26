package de.fridaprint.atelier;

import java.io.*;
import java.net.URI;
import java.nio.charset.StandardCharsets;

public class UpdateTest {
    interface Checked { void run() throws IOException; }
    static void reject(Checked action) throws Exception {
        try { action.run(); throw new AssertionError("Ungültige Eingabe akzeptiert"); }
        catch (IOException expected) {}
    }
    public static void main(String[] args) throws Exception {
        URI start=URI.create(UpdateSource.MANIFEST);
        String index="https://github.com/miri2577/FridaPrint/releases/download/v1.1/version.json";
        URI resolved=UpdateSource.redirect(start,index,"version.json");
        String asset="https://release-assets.githubusercontent.com/github-production-release-asset/1/2?sig=example";
        UpdateSource.redirect(resolved,asset,"version.json");
        URI apk=URI.create(UpdateSource.apkUrl("1.1"));
        if(!apk.toString().equals(index.replace("version.json","FridaPrint.apk"))) throw new AssertionError();
        UpdateSource.redirect(apk,asset,"FridaPrint.apk");
        for(String bad:new String[]{"../app","1.1-beta","2","1.2/../foo","2.1?x=y","1.2.3.4"}){
            reject(()->UpdateSource.apkUrl(bad));
        }
        for(String bad:new String[]{null,"",index.replace("miri2577","elsewhere"),index+"#test",index+"?x=1",
                index.replace("1.1","1.1-alpha"),index.replace("github.com","github.com.invalid"),
                "file:///test","https://user@release-assets.githubusercontent.com/foo",
                "https://objects.githubusercontent.com:5000/file",asset.replace("https:","http:"),
                "https://github.com/other/sample/releases/latest/download/version.json"}){
            reject(()->UpdateSource.redirect(start,bad,"version.json"));
        }
        reject(()->UpdateSource.redirect(apk,index,"FridaPrint.apk"));
        reject(()->UpdateSource.redirect(apk,UpdateSource.apkUrl("1.2"),"FridaPrint.apk"));
        byte[] abc="abc".getBytes(StandardCharsets.UTF_8);
        ByteArrayOutputStream out=new ByteArrayOutputStream();
        String hash=UpdateSource.copy(new ByteArrayInputStream(abc),out,3);
        if(!hash.equals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad") ||
           !java.util.Arrays.equals(out.toByteArray(),abc))throw new AssertionError();
        reject(()->UpdateSource.copy(new ByteArrayInputStream(abc),out,2));
        System.out.println("OK: GitHub stable release, redirect restrictions, size and digest.");
    }
}

package de.fridaprint.atelier;

import android.Manifest;
import android.app.*;
import android.bluetooth.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.net.Uri;
import android.os.*;
import android.provider.MediaStore;
import android.util.Base64;
import android.view.*;
import android.webkit.*;
import android.widget.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import org.json.JSONObject;

public final class Atelier extends Activity {
    private static final String APP="nl.karsten.silvergear.print", ROOT="https://fridaprint.invalid/";
    private static final int PICK=20,CAPTURE=21,DEST=22,CONNECT=23;
    private static final UUID SPP=UUID.fromString("00001101-0000-1000-8000-00805f9b34fb");
    private WebView web;
    private Uri camera;
    private String selection;
    private File target;
    private volatile byte[] currentImage;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final Handler ui=new Handler(Looper.getMainLooper());
    private volatile BluetoothSocket active;
    private boolean sending;
    private String deviceAddress;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        Updates.migrate(this);
        if(state!=null){
            String cameraUri=state.getString("camera");
            if(cameraUri!=null)camera=Uri.parse(cameraUri);
            selection=state.getString("kind");
            if(state.getString("target")!=null)target=new File(getCacheDir(),state.getString("target"));
        }
        File[] cache=PictureProvider.folder(this).listFiles();
        if(cache!=null)for(File f:cache)if(System.currentTimeMillis()-f.lastModified()>86400000L)f.delete();
        web=new WebView(this);
        FrameLayout root=new FrameLayout(this);
        root.setBackgroundColor(Color.rgb(230,244,243));root.addView(web);
        if(Build.VERSION.SDK_INT>=35){
            root.setOnApplyWindowInsetsListener((v,insets)->{
                android.graphics.Insets edges=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()|WindowInsets.Type.ime());
                v.setPadding(edges.left,edges.top,edges.right,edges.bottom);
                return WindowInsets.CONSUMED;
            });
        }
        setContentView(root);
        web.setBackgroundColor(Color.rgb(230,244,243));
        web.setOverScrollMode(View.OVER_SCROLL_NEVER);
        WebSettings settings=web.getSettings();
        settings.setAllowFileAccess(false);settings.setAllowContentAccess(false);
        settings.setDomStorageEnabled(true);settings.setJavaScriptEnabled(true);
        settings.setCacheMode(WebSettings.LOAD_NO_CACHE);
        web.setWebViewClient(new WebViewClient(){
            public boolean shouldOverrideUrlLoading(WebView w,WebResourceRequest r){return true;}
            public WebResourceResponse shouldInterceptRequest(WebView w,WebResourceRequest r){
                String uri=r.getUrl().toString();
                if(uri.startsWith(ROOT))try{
                    String name=uri.substring(ROOT.length());
                    byte[] photo=currentImage;
                    if(name.startsWith("input-")&&photo!=null){
                        return new WebResourceResponse("image/png",null,new ByteArrayInputStream(photo));
                    }
                    if(name.matches("(index[.]html|style[.]css|art[.]js|themes[.]js|studio[.]js|[a-z]+[.]ttf|bergsee[.]jpg)")){
                        String mime=name.endsWith(".js")?"application/javascript":name.endsWith(".html")?"text/html":
                            name.endsWith(".css")?"text/css":name.endsWith(".ttf")?"font/ttf":"image/jpeg";
                        return new WebResourceResponse(mime,mime.startsWith("text")||name.endsWith(".js")?"UTF-8":null,getAssets().open(name));
                    }
                }catch(IOException ignored){}
                return new WebResourceResponse("text/plain","UTF-8",404,"Not found",Collections.emptyMap(),new ByteArrayInputStream(new byte[0]));
            }
        });
        web.addJavascriptInterface(new Bridge(),"FridaPrint");
        web.loadUrl(ROOT+"index.html");
    }
    @Override protected void onSaveInstanceState(Bundle s){
        super.onSaveInstanceState(s);if(camera!=null)s.putString("camera",camera.toString());
        if(target!=null)s.putString("target",target.getName());s.putString("kind",selection);
    }
    @Override public void onBackPressed(){
        web.evaluateJavascript("window.goBack && goBack()",v->{if(!"true".equals(v))moveTaskToBack(true);});
    }
    private void runJs(String js){
        ui.post(()->{if(!isDestroyed()&&!isFinishing())web.evaluateJavascript(js,null);});
    }
    private void report(String title,String message){
        runJs("window.nativeReport && nativeReport("+JSONObject.quote(title)+","+JSONObject.quote(message)+")");
    }
    private final class Bridge {
        @JavascriptInterface public void pick(String kind){ui.post(()->choose(kind));}
        @JavascriptInterface public void paired(){ui.post(()->listPrinters());}
        @JavascriptInterface public void updates(){ui.post(()->new Updates(Atelier.this,worker).open());}
        @JavascriptInterface public void output(String mode,String uri){
            if(uri==null||uri.length()>8000000)return;
            worker.execute(()->{
                try{
                    String prefix=mode.equals("png")?"data:image/png;base64,":"data:image/jpeg;base64,";
                    if(!uri.startsWith(prefix))throw new IOException();
                    byte[] bytes=Base64.decode(uri.substring(prefix.length()),Base64.DEFAULT);
                    if(mode.equals("direct")){
                        Bitmap b=BitmapFactory.decodeByteArray(bytes,0,bytes.length);
                        if(b==null||b.getWidth()!=640||b.getHeight()!=860)throw new IOException();
                        ui.post(()->startPrint(b));return;
                    }
                    if(mode.equals("send")){
                        Uri out=PictureProvider.fresh("Frida-Print");
                        try(OutputStream s=new FileOutputStream(PictureProvider.file(Atelier.this,out))){s.write(bytes);}
                        ui.post(()->share(out));return;
                    }
                    if(!mode.equals("save")&&!mode.equals("png"))return;
                    String ext=mode.equals("png")?".png":".jpg";
                    File dest=new File(getCacheDir(),"export"+ext);
                    try(OutputStream s=new FileOutputStream(dest)){s.write(bytes);}
                    ui.post(()->save(dest,ext));
                }catch(Exception e){report("Das hat nicht geklappt","Bitte versuch es noch einmal.");}
            });
        }
    }
    private void choose(String kind){
        selection=kind;
        try{
            if(kind.equals("camera")){
                camera=PictureProvider.fresh("Kamera");
                Intent capture=new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
                capture.putExtra(MediaStore.EXTRA_OUTPUT,camera);
                capture.setClipData(ClipData.newRawUri("Kamera",camera));
                capture.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION|Intent.FLAG_GRANT_READ_URI_PERMISSION);
                startActivityForResult(capture,CAPTURE);
            }else{
                Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE);
                i.setType(kind.equals("overlay")?"image/png":"image/*");startActivityForResult(i,PICK);
            }
        }catch(RuntimeException e){report("Keine passende App","Mach ein Foto mit deiner Kamera und wähle es in der Galerie aus.");}
    }
    void save(File f,String ext){
        target=f;
        Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE);
        i.setType(ext.equals(".apk")?"application/vnd.android.package-archive":ext.equals(".png")?"image/png":"image/jpeg");
        i.putExtra(Intent.EXTRA_TITLE,ext.equals(".apk")?f.getName():"Frida-Print-"+System.currentTimeMillis()+ext);
        try{startActivityForResult(i,DEST);}catch(RuntimeException e){report("Speichern nicht möglich","Auf dem Gerät fehlt die Dateiauswahl.");}
    }
    private void share(Uri u){
        Intent i=new Intent(Intent.ACTION_SEND).setType("image/jpeg").setPackage(APP);
        i.setClipData(ClipData.newRawUri("Frida Print",u));
        i.putExtra(Intent.EXTRA_STREAM,u);i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try{startActivity(i);}
        catch(RuntimeException e){report("SilverGear Print fehlt","Installiere SilverGear Print von Karsten International oder speichere das Foto und wähle es dort in der Galerie aus.");}
    }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        Uri uri=request==CAPTURE?camera:data==null?null:data.getData();
        if(result!=RESULT_OK||uri==null)return;
        if(!"content".equals(uri.getScheme())){report("Andere Datei wählen","Bitte benutze die Android-Dateiauswahl.");return;}
        String kind=selection;
        File saved=target;
        worker.execute(()->{
            try{
                if(request==DEST){
                    try(InputStream input=new FileInputStream(saved);OutputStream out=getContentResolver().openOutputStream(uri,"wt")){
                        byte[] chunk=new byte[32768];int n;
                        while((n=input.read(chunk))!=-1)out.write(chunk,0,n);
                    }
                    saved.delete();report("Geschafft!",saved.getName().endsWith(".apk")?"Öffne die geprüfte APK am gewählten Speicherort und bestätige das Update in Android.":"Deine Datei ist gespeichert.");return;
                }
                ImageDecoder.Source source=ImageDecoder.createSource(getContentResolver(),uri);
                Bitmap image=ImageDecoder.decodeBitmap(source,(decoder,info,src)->{
                    int w=info.getSize().getWidth(),h=info.getSize().getHeight();
                    float f=Math.min(1f,2048f/Math.max(w,h));
                    decoder.setTargetSize(Math.max(1,Math.round(w*f)),Math.max(1,Math.round(h*f)));
                    decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
                });
                ByteArrayOutputStream bytes=new ByteArrayOutputStream();
                image.compress(Bitmap.CompressFormat.PNG,100,bytes);image.recycle();
                currentImage=bytes.toByteArray();
                runJs("inputImage('input-"+UUID.randomUUID()+".png',"+JSONObject.quote(kind)+")");
            }catch(Exception e){report("Datei nicht verfügbar","Bitte versuche es mit einer anderen Datei oder einem anderen Ordner.");}
            finally{if(request==CAPTURE){revokeUriPermission(uri,3);PictureProvider.file(this,uri).delete();}}
        });
    }
    private static boolean supported(BluetoothDevice d){
        String name=d.getName();
        return name!=null&&name.matches("(?i)^silvergear[ _-]?5582(?:[ _-].*)?$");
    }
    private BluetoothAdapter adapter(){
        BluetoothManager m=getSystemService(BluetoothManager.class);return m==null?null:m.getAdapter();
    }
    private void listPrinters(){
        if(sending)return;
        if(Build.VERSION.SDK_INT>=31&&checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)!=PackageManager.PERMISSION_GRANTED){
            requestPermissions(new String[]{Manifest.permission.BLUETOOTH_CONNECT},CONNECT);return;
        }
        try{
            BluetoothAdapter a=adapter();
            if(a==null||!a.isEnabled()){report("Bluetooth ist aus","Aktiviere Bluetooth oder nutze SilverGear Print.");return;}
            List<BluetoothDevice> devices=new ArrayList<>();
            for(BluetoothDevice d:a.getBondedDevices())if(supported(d))devices.add(d);
            if(devices.isEmpty()){
                report("Kein gekoppelter 5582","Kopple SilverGear_5582 in den Android-Einstellungen. Falls er nur in der Hersteller-App erscheint, nutze „Zu SilverGear Print“.");
                return;
            }
            String[] labels=new String[devices.size()];
            for(int i=0;i<devices.size();i++){
                BluetoothDevice d=devices.get(i);labels[i]=d.getName()+"  ·  "+d.getAddress().substring(12);
            }
            new AlertDialog.Builder(this).setTitle("Welcher Drucker?").setItems(labels,(dlg,i)->{
                BluetoothDevice chosen=devices.get(i);
                new AlertDialog.Builder(this).setTitle("Ein Blatt bedrucken?")
                    .setMessage("Experimenteller Direktdruck mit "+labels[i]+". Farben und Ränder können abweichen. Nur starten, wenn der Drucker bereit ist.")
                    .setNegativeButton("Abbrechen",null).setPositiveButton("Einmal drucken",(confirm,which)->{
                        deviceAddress=chosen.getAddress();runJs("exportFile('direct')");
                    }).show();
            }).setNegativeButton("Zurück",null).show();
        }catch(RuntimeException e){report("Bluetooth nicht verfügbar","Nutze bitte SilverGear Print.");}
    }
    @Override public void onRequestPermissionsResult(int code,String[] perms,int[] result){
        super.onRequestPermissionsResult(code,perms,result);
        if(code==CONNECT&&result.length>0&&result[0]==PackageManager.PERMISSION_GRANTED)listPrinters();
        else report("Keine Verbindung","Über SilverGear Print kannst du ohne diese Freigabe weiterdrucken.");
    }
    private static void stop(BluetoothSocket s){if(s!=null)try{s.close();}catch(IOException ignored){}}
    private void startPrint(Bitmap b){
        if(sending||deviceAddress==null)return;
        String address=deviceAddress;deviceAddress=null;sending=true;
        AlertDialog status=new AlertDialog.Builder(this).setTitle("Direktdruck").setMessage("Verbindung wird aufgebaut …").setCancelable(false).show();
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        worker.execute(()->{
            String result;
            try{
                BluetoothDevice device=adapter().getRemoteDevice(address);
                if(!supported(device)||device.getBondState()!=BluetoothDevice.BOND_BONDED)throw new IOException();
                Bitmap page=Bitmap.createBitmap(640,860,Bitmap.Config.ARGB_8888);
                Canvas c=new Canvas(page);c.drawColor(Color.WHITE);
                c.drawBitmap(b,null,new Rect(17,36,623,850),new Paint(Paint.FILTER_BITMAP_FLAG));
                int[] rgb=new int[640*860];page.getPixels(rgb,0,640,0,0,640,860);page.recycle();b.recycle();
                final BluetoothSocket socket=device.createRfcommSocketToServiceRecord(SPP);
                active=socket;
                Runnable timeout=()->stop(socket);
                try{
                    ui.postDelayed(timeout,20000);socket.connect();
                    Print5582.transmit(rgb,socket.getInputStream(),socket.getOutputStream(),(count,total)->{
                        ui.removeCallbacks(timeout);ui.postDelayed(timeout,15000);
                        ui.post(()->status.setMessage("Bild übertragen · "+count+" von "+total));
                    });
                    result="Der Drucker hat alle Bildblöcke bestätigt. Bitte warte, bis das Foto fertig ist.";
                }finally{ui.removeCallbacks(timeout);stop(socket);active=null;}
            }catch(Exception e){
                result="Übertragung nicht bestätigt. Bitte prüfe erst, ob der Drucker schon druckt. Falls nicht, nutze SilverGear Print.";
            }
            String message=result;
            ui.post(()->{
                sending=false;if(isDestroyed())return;status.dismiss();
                getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                report("Direktdruck",message);
            });
        });
    }
    @Override protected void onDestroy(){
        stop(active);worker.shutdownNow();web.removeJavascriptInterface("FridaPrint");web.destroy();super.onDestroy();
    }
}

package de.fridaprint.atelier;

import android.app.*;
import android.bluetooth.*;
import android.content.*;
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
    private static final String ROOT="https://fridaprint.invalid/";
    private static final int PICK=20,CAPTURE=21,DEST=22;
    private static final UUID SPP=UUID.fromString("00001101-0000-1000-8000-00805f9b34fb");
    private WebView web;
    private Uri camera;
    private String selection;
    private File target;
    private volatile byte[] currentImage;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final Handler ui=new Handler(Looper.getMainLooper());
    private volatile BluetoothSocket active;
    private final PrinterSetup setup=new PrinterSetup(this);
    private boolean sending;
    private Print5582.Profile printProfile=Print5582.Profile.YELLOW;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        Updates.migrate(this);
        String profile=getPreferences(MODE_PRIVATE).getString("profile",Print5582.Profile.YELLOW.name());
        try{printProfile=Print5582.Profile.valueOf(profile);}catch(IllegalArgumentException ignored){}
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
    void report(String title,String message){
        runJs("window.nativeReport && nativeReport("+JSONObject.quote(title)+","+JSONObject.quote(message)+")");
    }
    private final class Bridge {
        @JavascriptInterface public void pick(String kind){ui.post(()->choose(kind));}
        @JavascriptInterface public void printers(boolean search){ui.post(()->{if(!sending)setup.open(search);});}
        @JavascriptInterface public void colors(){ui.post(()->{if(!sending)chooseColors();});}
        @JavascriptInterface public void updates(){ui.post(()->new Updates(Atelier.this,worker).open());}
        @JavascriptInterface public void output(String mode,String uri){
            if(uri==null||uri.length()>8000000)return;
            if("direct".equals(mode)||"compare".equals(mode)){
                ui.post(()->{
                    if(!sending&&!isDestroyed()&&!isFinishing())
                        setup.forPrint(device->startPrint(device,uri,"compare".equals(mode)));
                });
                return;
            }
            worker.execute(()->{
                try{
                    String prefix=mode.equals("png")?"data:image/png;base64,":"data:image/jpeg;base64,";
                    if(!uri.startsWith(prefix))throw new IOException();
                    byte[] bytes=Base64.decode(uri.substring(prefix.length()),Base64.DEFAULT);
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
                camera=PictureProvider.cameraUri();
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
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request==PrinterSetup.ENABLE){setup.enabled(result==RESULT_OK);return;}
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
    @Override public void onRequestPermissionsResult(int code,String[] perms,int[] result){
        super.onRequestPermissionsResult(code,perms,result);
        if(code==PrinterSetup.LIST||code==PrinterSetup.SEARCH)setup.permissions(code,result);
    }
    void printerReady(BluetoothDevice d,Print5582.Status state){
        if(isDestroyed()||isFinishing()||sending)return;
        boolean tested=state!=null;
        AlertDialog.Builder dialog=new AlertDialog.Builder(this)
            .setTitle(tested?"Druckerstatus":"Gekoppelter Drucker")
            .setMessage(PrinterSetup.label(d)+"\n\n"+(tested?state.describe():
                "Prüfe Papier, Kartusche und Akku ohne zu drucken."))
            .setNegativeButton("Zurück",null)
            .setNeutralButton(tested?"Aktualisieren":"Status prüfen",(dlg,i)->testConnection(d));
        dialog.setPositiveButton("Als Drucker wählen",(dlg,i)->{
            setup.remember(d);
            report("Drucker ausgewählt","Tippe auf Drucken, um dein Bild zu drucken.");
        }).show();
    }
    private void chooseColors(){
        Print5582.Profile[] profiles=Print5582.Profile.values();
        String[] choices=new String[profiles.length];
        for(int i=0;i<profiles.length;i++)choices[i]=profiles[i].label;
        new AlertDialog.Builder(this).setTitle("Druckfarben")
            .setSingleChoiceItems(choices,printProfile.ordinal(),null)
            .setNegativeButton("Zurück",null)
            .setPositiveButton("Speichern",(dialog,which)->{
                int index=((AlertDialog)dialog).getListView().getCheckedItemPosition();
                if(index>=0){
                    printProfile=profiles[index];
                    getPreferences(MODE_PRIVATE).edit().putString("profile",printProfile.name()).apply();
                }
            }).show();
    }
    private BluetoothSocket printerSocket(BluetoothDevice device)throws IOException{
        if(!PrinterSetup.supported(device)||device.getBondState()!=BluetoothDevice.BOND_BONDED)throw new IOException();
        return device.createRfcommSocketToServiceRecord(SPP);
    }
    void testConnection(BluetoothDevice device){
        if(sending||isDestroyed()||isFinishing())return;
        sending=true;
        AlertDialog status=new AlertDialog.Builder(this).setTitle("Druckerstatus")
            .setMessage("Verbinde mit dem Drucker …").setCancelable(false).show();
        worker.execute(()->{
            boolean connected=false;
            Print5582.Status state=null;
            try{
                BluetoothSocket socket=printerSocket(device);
                active=socket;
                Runnable timeout=()->stop(socket);
                try{
                    if(Thread.currentThread().isInterrupted())return;
                    ui.postDelayed(timeout,20000);
                    socket.connect();
                    connected=true;
                    ui.removeCallbacks(timeout);ui.postDelayed(timeout,7000);
                    ui.post(()->status.setMessage("Status wird abgefragt …"));
                    state=Print5582.queryStatus(socket.getInputStream(),socket.getOutputStream());
                }finally{ui.removeCallbacks(timeout);stop(socket);active=null;}
            }catch(IOException|RuntimeException ignored){}
            boolean ok=connected;
            Print5582.Status snapshot=state;
            ui.post(()->{
                sending=false;
                if(isDestroyed()||isFinishing())return;
                status.dismiss();
                if(snapshot!=null)printerReady(device,snapshot);
                else new AlertDialog.Builder(this).setTitle(ok?"Status unbekannt":"Keine Verbindung")
                    .setMessage(ok?"Bluetooth verbunden, aber keine gültige Statusantwort. Es wurde nichts gedruckt.":
                        "Es wurde nichts gedruckt. Prüfe, ob der Drucker eingeschaltet ist. Trenne bei Bedarf andere Bluetooth-Verbindungen zum Drucker.")
                    .setNegativeButton("Zurück",null)
                    .setPositiveButton("Erneut testen",(dlg,i)->testConnection(device)).show();
            });
        });
    }
    private static void stop(BluetoothSocket s){if(s!=null)try{s.close();}catch(IOException ignored){}}
    private static int[] raster(Bitmap photo,Print5582.Profile profile,boolean compare){
        int w=Print5582.WIDTH,h=Print5582.HEIGHT;
        Bitmap page=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
        Canvas canvas=new Canvas(page);
        canvas.drawColor(Color.WHITE);
        Paint paint=new Paint(Paint.FILTER_BITMAP_FLAG|Paint.ANTI_ALIAS_FLAG);
        int[] rgb=new int[w*h];
        if(compare){
            paint.setTextSize(20);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTypeface(Typeface.DEFAULT_BOLD);
            for(Print5582.Profile variant:Print5582.Profile.values()){
                int i=variant.ordinal(),x=167+306*(i%2),y=36+408*(i/2);
                canvas.drawBitmap(photo,null,new Rect(x-138,y,x+138,y+371),paint);
                canvas.drawText(variant.label.substring(0,1),x,y+395,paint);
            }
        }else canvas.drawBitmap(photo,null,new Rect(17,36,623,850),paint);
        page.getPixels(rgb,0,w,0,0,w,h);
        page.recycle();
        if(compare){
            Print5582.Profile[] profiles=Print5582.Profile.values();
            for(int y=0;y<h;y++)for(int x=0;x<w;x++){
                int i=y*w+x;
                rgb[i]=Print5582.adjust(rgb[i],profiles[(y<440?0:2)+(x<w/2?0:1)]);
            }
        }else Print5582.adjustPage(rgb,profile);
        return rgb;
    }
    private void startPrint(BluetoothDevice device,String uri,boolean compare){
        if(sending||isDestroyed()||isFinishing())return;
        sending=true;
        Print5582.Profile profile=printProfile;
        AlertDialog status=new AlertDialog.Builder(this).setTitle("Dein Bild").setMessage("Verbinde mit dem Drucker …").setCancelable(false).show();
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        worker.execute(()->{
            String result;
            boolean connected=false;
            class Job implements Print5582.Progress {
                boolean started,transferred;
                Runnable timeout;
                void deadline(long millis){
                    ui.removeCallbacks(timeout);
                    ui.postDelayed(timeout,millis);
                }
                @Override public void ready(){
                    started=true;
                    deadline(20000);
                    phase("Bild wird übertragen …");
                }
                @Override public void received(int count,int total){
                    transferred=count==total;
                    deadline(transferred?120000:15000);
                    phase(transferred?"Bild übertragen. Warte auf den Drucker …":"Bild übertragen · "+count+" von "+total);
                }
                @Override public void phase(String text){
                    ui.post(()->{if(!isDestroyed()&&status.isShowing())status.setMessage(text);});
                }
            }
            Job job=new Job();
            try{
                String prefix="data:image/jpeg;base64,";
                if(!uri.startsWith(prefix))throw new IOException();
                byte[] bytes=Base64.decode(uri.substring(prefix.length()),Base64.DEFAULT);
                Bitmap b=BitmapFactory.decodeByteArray(bytes,0,bytes.length);
                if(b==null||b.getWidth()!=Print5582.WIDTH||b.getHeight()!=Print5582.HEIGHT)throw new IOException();
                int[] rgb=raster(b,profile,compare);
                b.recycle();
                final BluetoothSocket socket=printerSocket(device);
                active=socket;
                job.timeout=()->stop(socket);
                try{
                    job.deadline(20000);socket.connect();connected=true;
                    job.deadline(7000);
                    job.phase("Prüfe den Druckerstatus …");
                    Print5582.transmit(rgb,socket.getInputStream(),socket.getOutputStream(),job);
                    result="Fertig! Du kannst dein Foto nehmen.";
                }finally{ui.removeCallbacks(job.timeout);stop(socket);active=null;}
            }catch(Print5582.PrinterFault e){
                result=e.getMessage()+(job.started?" Bitte vor einem neuen Versuch den Drucker prüfen.":" Es wurden keine Bilddaten gesendet.");
            }catch(Exception e){
                if(!job.started)result=connected?"Der Drucker antwortet nicht. Bitte hol einen Erwachsenen.":"Ist der Drucker an? Stell ihn neben dein Handy und versuche es noch einmal.";
                else result=(job.transferred?"Bild übertragen, aber Druckende nicht bestätigt.":"Übertragung nicht bestätigt.")+
                    " Bitte sieh am Drucker nach, bevor du erneut druckst.";
            }
            String message=result;
            ui.post(()->{
                sending=false;if(isDestroyed())return;status.dismiss();
                getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                report("Dein Bild",message);
            });
        });
    }
    @Override protected void onDestroy(){
        setup.close();stop(active);worker.shutdownNow();web.removeJavascriptInterface("FridaPrint");web.destroy();super.onDestroy();
    }
}

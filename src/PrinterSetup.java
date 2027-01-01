package de.fridaprint.atelier;

import android.Manifest;
import android.app.AlertDialog;
import android.bluetooth.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.location.LocationManager;
import android.os.*;
import java.util.*;
import java.util.function.Consumer;

/** Main-thread Bluetooth discovery and bonding. No access to print data. */
final class PrinterSetup {
    static final int LIST=23, SEARCH=24, ENABLE=25;
    private final Atelier app;
    private final Handler ui=new Handler(Looper.getMainLooper());
    private final Set<BluetoothDevice> found=new LinkedHashSet<>();
    private BluetoothAdapter adapter;
    private boolean scanning, resumeSearch;
    private Consumer<BluetoothDevice> pendingPrint;
    private AlertDialog progress;
    private BluetoothDevice pairing;
    private long deadline;
    private boolean sawBonding;

    PrinterSetup(Atelier app){this.app=app;}

    static boolean supported(BluetoothDevice d){
        String name=d.getName();
        return name!=null&&name.matches("(?i)^silvergear[ _-]?5582(?:[ _-].*)?$");
    }
    static String label(BluetoothDevice d){
        return "SilverGear 5582  ·  "+d.getAddress().substring(12);
    }
    void remember(BluetoothDevice d){
        app.getPreferences(Context.MODE_PRIVATE).edit().putString("printer",d.getAddress()).apply();
    }
    void forPrint(Consumer<BluetoothDevice> print){
        if(pendingPrint==null)open(false,print);
    }
    void open(boolean search){open(search,null);}
    private void open(boolean search,Consumer<BluetoothDevice> print){
        if(scanning||pairing!=null||app.isDestroyed()||app.isFinishing())return;
        try{
            BluetoothManager manager=app.getSystemService(BluetoothManager.class);
            adapter=manager==null?null:manager.getAdapter();
            if(adapter==null){app.report("Bluetooth fehlt","Dieses Gerät unterstützt kein Bluetooth.");return;}
            List<String> needed=new ArrayList<>();
            if(Build.VERSION.SDK_INT>=31){
                needed.add(Manifest.permission.BLUETOOTH_CONNECT);
                if(search)needed.add(Manifest.permission.BLUETOOTH_SCAN);
            }else if(search)needed.add(Manifest.permission.ACCESS_FINE_LOCATION);
            needed.removeIf(p->app.checkSelfPermission(p)==PackageManager.PERMISSION_GRANTED);
            if(!needed.isEmpty()){
                pendingPrint=print;
                app.requestPermissions(needed.toArray(new String[0]),search?SEARCH:LIST);
                return;
            }
            if(!adapter.isEnabled()){
                pendingPrint=print;
                resumeSearch=search;
                app.startActivityForResult(new Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE),ENABLE);
                return;
            }
            if(search){discover();return;}
            List<BluetoothDevice> paired=new ArrayList<>();
            for(BluetoothDevice d:adapter.getBondedDevices())if(supported(d))paired.add(d);
            if(print!=null&&!paired.isEmpty()){
                String saved=app.getPreferences(Context.MODE_PRIVATE).getString("printer",null);
                for(BluetoothDevice device:paired){
                    if(device.getAddress().equals(saved)||(saved==null&&paired.size()==1)){
                        remember(device);
                        print.accept(device);
                        return;
                    }
                }
                // Never silently switch to another printer if the saved bond is gone.
                String[] labels=new String[paired.size()];
                for(int i=0;i<labels.length;i++)labels[i]=label(paired.get(i));
                new AlertDialog.Builder(app).setTitle("Wo soll dein Bild gedruckt werden?")
                    .setItems(labels,(dlg,index)->{
                        BluetoothDevice device=paired.get(index);
                        remember(device);
                        print.accept(device);
                    }).setNegativeButton("Zurück",null).show();
                return;
            }
            choose(paired,false);
        }catch(RuntimeException e){unavailable();}
    }
    void enabled(boolean ok){
        Consumer<BluetoothDevice> print=pendingPrint;
        pendingPrint=null;
        if(ok)open(resumeSearch,print);
        else app.report("Bluetooth ist aus","Für den Direktdruck muss Bluetooth eingeschaltet sein.");
    }
    void permissions(int code,int[] results){
        Consumer<BluetoothDevice> print=pendingPrint;
        pendingPrint=null;
        if(results.length>0&&Arrays.stream(results).allMatch(r->r==PackageManager.PERMISSION_GRANTED)){
            open(code==SEARCH,print);return;
        }
        app.report("Freigabe fehlt",Build.VERSION.SDK_INT>=31?
            "Erlaube Frida Print in den App-Einstellungen den Zugriff auf Geräte in der Nähe.":
            "Android benötigt die Standortfreigabe zur Suche. Bereits gekoppelte Drucker kannst du ohne Suche auswählen.");
    }
    private void choose(List<BluetoothDevice> devices,boolean search){
        AlertDialog.Builder dialog=new AlertDialog.Builder(app).setNegativeButton("Zurück",null);
        if(devices.isEmpty()){
            dialog.setTitle(search?"Kein 5582 gefunden":"Noch kein 5582 gekoppelt")
                .setMessage("Schalte den Drucker ein und stelle ihn neben das Handy. Bitte einen Erwachsenen um Hilfe.")
                .setPositiveButton(search?"Erneut suchen":"Drucker suchen",(dlg,i)->open(true));
        }else{
            String[] labels=new String[devices.size()];
            for(int i=0;i<labels.length;i++)labels[i]=label(devices.get(i));
            dialog.setTitle(search?"Gefundene Drucker":"Gekoppelte Drucker")
                .setItems(labels,(dlg,i)->select(devices.get(i)));
        }
        dialog.show();
    }

    private void discover(){
        if(Build.VERSION.SDK_INT<31){
            LocationManager location=app.getSystemService(LocationManager.class);
            if(location!=null&&!location.isLocationEnabled()){
                app.report("Standort einschalten","Diese Android-Version benötigt den Standort für die Bluetooth-Suche. Frida Print bestimmt deinen Standort nicht.");
                return;
            }
        }
        found.clear();
        IntentFilter filter=new IntentFilter(BluetoothDevice.ACTION_FOUND);
        filter.addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED);
        // Bluetooth broadcasts originate from a privileged process outside the app.
        if(Build.VERSION.SDK_INT>=33)app.registerReceiver(receiver,filter,Context.RECEIVER_EXPORTED);
        else app.registerReceiver(receiver,filter);
        scanning=true;
        if(!adapter.startDiscovery()){
            close();
            app.report("Suche nicht gestartet","Warte kurz und versuche die Druckersuche erneut.");
            return;
        }
        progress=new AlertDialog.Builder(app).setTitle("Suche SilverGear 5582 …")
            .setMessage("Lass den Drucker eingeschaltet und in der Nähe des Handys.")
            .setNegativeButton("Abbrechen",(dlg,i)->close()).setOnCancelListener(dlg->close()).show();
        ui.postDelayed(this::finishSearch,25000);
    }
    private final BroadcastReceiver receiver=new BroadcastReceiver(){
        @Override public void onReceive(Context context,Intent intent){
            if(!scanning)return;
            try{
                if(BluetoothAdapter.ACTION_DISCOVERY_FINISHED.equals(intent.getAction())){finishSearch();return;}
                BluetoothDevice d=intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
                if(d!=null&&supported(d))found.add(d);
            }catch(RuntimeException e){unavailable();}
        }
    };
    private void finishSearch(){
        if(!scanning)return;
        List<BluetoothDevice> devices=new ArrayList<>(found);
        close();
        if(!app.isDestroyed()&&!app.isFinishing())choose(devices,true);
    }
    private void select(BluetoothDevice d){
        try{
            if(!supported(d)){unavailable();return;}
            if(d.getBondState()==BluetoothDevice.BOND_BONDED){app.printerReady(d,null);return;}
            new AlertDialog.Builder(app).setTitle("Drucker koppeln?")
                .setMessage(label(d)+"\nBestätige die Kopplung in Android. Danach prüfen wir die Verbindung ohne zu drucken.")
                .setPositiveButton("Koppeln",(dlg,i)->bond(d)).setNegativeButton("Zurück",null).show();
        }catch(RuntimeException e){unavailable();}
    }
    private void bond(BluetoothDevice d){
        try{
            int state=d.getBondState();
            if(state==BluetoothDevice.BOND_BONDED){app.testConnection(d);return;}
            sawBonding=state==BluetoothDevice.BOND_BONDING;
            if(!sawBonding&&!d.createBond()){bondFailed();return;}
            pairing=d;
            deadline=SystemClock.elapsedRealtime()+60000;
            progress=new AlertDialog.Builder(app).setTitle("Kopplung läuft …")
                .setMessage("Bestätige bei Bedarf die Bluetooth-Anfrage von Android.")
                .setNegativeButton("Warten beenden",(dlg,i)->close()).setOnCancelListener(dlg->close()).show();
            checkBond();
        }catch(RuntimeException e){unavailable();}
    }
    // createBond() only starts pairing. Wait for Android's actual bond state.
    private void checkBond(){
        if(pairing==null)return;
        try{
            int state=pairing.getBondState();
            if(state==BluetoothDevice.BOND_BONDED){
                BluetoothDevice d=pairing;
                close();
                app.testConnection(d);
                return;
            }
            if(state==BluetoothDevice.BOND_BONDING)sawBonding=true;
            if((sawBonding&&state==BluetoothDevice.BOND_NONE)||SystemClock.elapsedRealtime()>=deadline){
                bondFailed();return;
            }
            ui.postDelayed(this::checkBond,500);
        }catch(RuntimeException e){unavailable();}
    }
    private void bondFailed(){
        close();
        app.report("Kopplung nicht bestätigt","Prüfe die Bluetooth-Anfrage in Android und versuche es erneut.");
    }
    private void unavailable(){
        close();
        app.report("Bluetooth nicht verfügbar","Prüfe Bluetooth und die Berechtigungen von Frida Print.");
    }
    void close(){
        pendingPrint=null;
        ui.removeCallbacksAndMessages(null);
        if(scanning){
            scanning=false;
            app.unregisterReceiver(receiver);
            try{if(adapter.isDiscovering())adapter.cancelDiscovery();}catch(RuntimeException ignored){}
        }
        found.clear();
        pairing=null;
        if(progress!=null){progress.dismiss();progress=null;}
    }
}

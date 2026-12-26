package de.fridaprint.atelier;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import java.io.File;
import java.io.FileNotFoundException;
import java.util.UUID;

/** Only camera captures and explicit exports may be shared. Grants apply to one URI at a time. */
public final class PictureProvider extends ContentProvider {
    static final String AUTHORITY="de.fridaprint.atelier.pic";
    static File folder(Context c) { File dir=new File(c.getCacheDir(),"pictures");dir.mkdirs();return dir; }
    static Uri fresh(String prefix) {
        return Uri.parse("content://"+AUTHORITY+"/"+prefix+"-"+UUID.randomUUID()+".jpg");
    }
    static File file(Context c, Uri u) {
        String name=u.getLastPathSegment();
        if (!AUTHORITY.equals(u.getAuthority()) || u.getPathSegments().size()!=1 || name==null ||
            !name.matches("(Kamera|Frida-Print)-[a-f0-9-]{36}\\.jpg")) throw new SecurityException();
        return new File(folder(c),name);
    }
    public boolean onCreate(){return true;}
    public String getType(Uri uri){return "image/jpeg";}
    public ParcelFileDescriptor openFile(Uri uri,String mode) throws FileNotFoundException{
        File f=file(getContext(),uri);
        if (!mode.equals("r") && !f.getName().startsWith("Kamera-")) throw new SecurityException();
        return ParcelFileDescriptor.open(f,ParcelFileDescriptor.parseMode(mode));
    }
    public Cursor query(Uri uri,String[] fields,String filter,String[] args,String sort){
        File f=file(getContext(),uri);
        if(fields==null)fields=new String[]{OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE};
        MatrixCursor cursor=new MatrixCursor(fields);
        Object[] values=new Object[fields.length];
        for(int i=0;i<fields.length;i++){
            if(OpenableColumns.DISPLAY_NAME.equals(fields[i]))values[i]=f.getName();
            if(OpenableColumns.SIZE.equals(fields[i]))values[i]=f.length();
        }
        cursor.addRow(values);return cursor;
    }
    public Uri insert(Uri u,ContentValues c){throw new UnsupportedOperationException();}
    public int delete(Uri u,String s,String[] a){throw new UnsupportedOperationException();}
    public int update(Uri u,ContentValues c,String s,String[] a){throw new UnsupportedOperationException();}
}

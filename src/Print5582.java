package de.fridaprint.atelier;

import java.io.*;
import java.nio.*;

/** Experimental, one uncompressed 5582 print. No discovery, configuration or firmware operations. */
final class Print5582 {
    static final int WIDTH=640, HEIGHT=860, PIXELS=WIDTH*HEIGHT, BLOCK=100352;
    private static final int MAGIC=0xddccbbaa;
    private static final int PRINT=30, BLOCKS=(PIXELS+BLOCK-1)/BLOCK;

    interface Progress {
        void received(int count, int total);
        default void phase(String message){}
        default void ready(){}
    }
    private static ByteBuffer little(int length){return ByteBuffer.allocate(length).order(ByteOrder.LITTLE_ENDIAN);}
    // The device uses reflected CRC-32 with a zero initial register and final complement.
    static int checksum(byte[] bytes) {
        int state=0;
        for(byte b:bytes){
            state ^= b & 255;
            for(int bit=0;bit<8;bit++) state=(state>>>1)^((state&1)==0?0:0xedb88320);
        }
        return ~state;
    }
    static byte[] frame(byte[] body) {
        return little(17+body.length).putInt(MAGIC).putInt(body.length).putInt(0)
            .put(body).putInt(checksum(body)).put((byte)3).array();
    }
    private static void send(OutputStream out,byte[] body) throws IOException {
        byte[] raw=frame(body);
        for(int i=0;i<raw.length;i+=1024) out.write(raw,i,Math.min(1024,raw.length-i));
        out.flush();
    }
    // 0x08 is a solicited status snapshot. 0x09 carries asynchronous events.
    private static final int STATUS=8, EVENT=9;
    static final class PrinterFault extends IOException {
        PrinterFault(String message){super(message);}
    }
    static final class Status {
        final int flags;
        private static final String[] LABELS={
            "Kartusche fehlt oder sitzt nicht richtig.", "Fotopapier fehlt. Bitte nachfüllen.",
            "Kartusche nicht lesbar.", "Fehler bei der Datenübertragung.",
            "Papierstau.", "Drucker meldet einen Druckfehler.",
            "Farbband prüfen.", "Akku schwach. Bitte aufladen.",
            "Positionierungsfehler.", "Druckkopf zu heiß. Abkühlen lassen.",
            "Akku zu heiß. Abkühlen lassen.", "Farbband passt nicht.",
            "Bitte das fertige Foto entnehmen.", "Farbband fehlt oder ist aufgebraucht.",
            "Drucker wird zurückgesetzt.", null,
            "Akku wird geladen.", "Selbsttest läuft.", "Kartusche gewechselt. Bitte prüfen."
        };
        Status(byte[] data,int offset)throws IOException{
            if(data.length<offset+3)throw new IOException("Unvollständiger Druckerstatus.");
            flags=(data[offset]&255)|((data[offset+1]&255)<<8)|((data[offset+2]&255)<<16);
        }
        boolean blocked(){return (flags&~0x10000)!=0;}
        String describe(){
            if(flags==0)return "Der Drucker meldet keinen Fehler.";
            StringBuilder text=new StringBuilder();
            for(int i=0;i<LABELS.length;i++){
                if((flags&(1<<i))!=0&&LABELS[i]!=null)text.append(LABELS[i]).append('\n');
            }
            if((flags&~0x77fff)!=0)text.append("Unbekannter Druckerstatus. Bitte Gerät prüfen.");
            return text.toString().trim();
        }
        void requireReady()throws PrinterFault{
            if(blocked())throw new PrinterFault(describe());
        }
    }
    private static byte[] readFrame(DataInputStream in)throws IOException{
        if(Integer.reverseBytes(in.readInt())!=MAGIC)throw new IOException("Unbekannte Druckerantwort.");
        int size=Integer.reverseBytes(in.readInt());
        if(size<4||size>65536)throw new IOException("Unbekannte Antwortlänge.");
        in.readInt();
        byte[] data=new byte[size];in.readFully(data);
        if(Integer.reverseBytes(in.readInt())!=checksum(data)||in.readUnsignedByte()!=3)
            throw new IOException("Fehler in der Druckerantwort.");
        return data;
    }
    private static void requireOK(byte[] data)throws IOException{
        if(data[2]!=0||data[3]!=0)throw new PrinterFault("Der Drucker hat die Anfrage abgelehnt.");
    }
    static Status queryStatus(InputStream input,OutputStream out)throws IOException{
        DataInputStream in=new DataInputStream(input);
        send(out,new byte[]{STATUS,0});
        for(int i=0;i<48;i++){
            byte[] data=readFrame(in);
            if(data[0]!=STATUS||data[1]!=0)continue;
            requireOK(data);
            return new Status(data,4);
        }
        throw new IOException("Keine Statusantwort.");
    }

    // A block acknowledgement is not proof of a physical print. Only event 1 reports its result.
    private static void await(DataInputStream in,Progress progress,boolean finishing)throws IOException{
        for(int i=0;i<128;i++){
            byte[] data=readFrame(in);
            if(data[1]!=0)continue;
            if(data[0]==PRINT){
                requireOK(data);
                if(!finishing&&data.length==9)return;
            }else if(data[0]==STATUS){
                requireOK(data);
                new Status(data,4).requireReady();
            }else if(data[0]==EVENT){
                requireOK(data);
                if(data.length<6)throw new IOException("Unvollständige Druckmeldung.");
                switch(data[4]){
                    case 0:
                        Status status=new Status(data,5);
                        if(finishing&&(status.flags&0x1000)!=0&&(status.flags&~0x11000)==0)
                            progress.phase(status.describe());
                        else status.requireReady();
                        break;
                    case 1:
                        if(data[5]!=0)throw new PrinterFault("Der Drucker meldet einen fehlgeschlagenen Druck.");
                        if(finishing)return;
                        break;
                    case 3:
                        switch(data[5]){
                            case 0: progress.phase("Druck läuft …");break;
                            case 2: progress.phase("Gelb · 1 von 4");break;
                            case 3: progress.phase("Magenta · 2 von 4");break;
                            case 4: progress.phase("Cyan · 3 von 4");break;
                            case 5: progress.phase("Laminieren · 4 von 4");break;
                        }
                        break;
                }
            }
        }
        throw new IOException("Keine Bestätigung.");
    }
    // Experimental print adjustments. Keep the original file and the transfer protocol unchanged.
    enum Profile {
        ORIGINAL("A · Original"), LIGHT("B · Heller"),
        VIVID("C · Heller und kräftiger"), YELLOW("D · Wie C mit klarerem Gelb");
        final String label;
        Profile(String label){this.label=label;}
    }
    private static int clamp(int x){return Math.max(0,Math.min(255,x));}
    private static int lift(int x){
        // Lift midtones by up to 20 levels without changing black or paper white.
        return x+(x*(255-x)*80+32512)/65025;
    }
    static int adjust(int pixel,Profile profile){
        if(profile==Profile.ORIGINAL)return pixel;
        int red=pixel>>>16&255,green=pixel>>>8&255,blue=pixel&255;
        int r=lift(red),g=lift(green),b=lift(blue);
        if(profile==Profile.VIVID||profile==Profile.YELLOW){
            int luma=(54*r+183*g+19*b+128)>>8;
            r=clamp(r+(r-luma)/5);
            g=clamp(g+(g-luma)/5);
            b=clamp(b+(b-luma)/5);
        }
        if(profile==Profile.YELLOW&&red>green&&green>blue){
            // Fade in toward yellow. Leave reds, orange skin tones and neutrals alone.
            int weight=clamp((green-blue)*4-(red-blue)*2);
            g+=((r-g)*weight*2+382)/765;
        }
        return (pixel&0xff000000)|(r<<16)|(g<<8)|b;
    }
    static void adjustPage(int[] pixels,Profile profile){
        if(profile==Profile.ORIGINAL)return;
        for(int i=0;i<pixels.length;i++)pixels[i]=adjust(pixels[i],profile);
    }
    static void transmit(int[] argb,InputStream input,OutputStream out,Progress progress) throws IOException {
        if(argb.length!=PIXELS)throw new IOException("Falsches Format.");
        DataInputStream in=new DataInputStream(new BufferedInputStream(input));
        queryStatus(in,out).requireReady();
        progress.ready();
        send(out,little(16).putShort((short)PRINT).put((byte)255).putInt(HEIGHT).putInt(WIDTH)
             .putInt(PIXELS*3).put((byte)0).array());
        // Approximate yellow, magenta and cyan with the respective complements of sRGB.
        // Rotate the paper raster by 180 degrees for the feed direction.
        for(int plane=0;plane<3;plane++){
            for(int block=0;block<BLOCKS;block++){
                int pos=block*BLOCK,count=Math.min(BLOCK,PIXELS-pos);
                ByteBuffer body=little(15+count).putShort((short)PRINT).put((byte)(1+plane))
                    .putInt(block).putInt(BLOCKS).putInt(pos);
                for(int p=pos;p<pos+count;p++)body.put((byte)~(argb[PIXELS-1-p]>>>(plane*8)));
                send(out,body.array());
                await(in,progress,false);
                progress.received(plane*BLOCKS+block+1,BLOCKS*3);
            }
        }
        await(in,progress,true);
    }
}

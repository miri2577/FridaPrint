package de.fridaprint.atelier;

import java.io.*;
import java.nio.*;

/** Experimental, one uncompressed 5582 print. No discovery, configuration or firmware operations. */
final class Print5582 {
    static final int WIDTH=640, HEIGHT=860, PIXELS=WIDTH*HEIGHT, BLOCK=100352;
    private static final int MAGIC=0xddccbbaa;
    private static final int PRINT=30, BLOCKS=(PIXELS+BLOCK-1)/BLOCK;

    interface Progress { void received(int count, int total); }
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
    private static void waitForBlock(DataInputStream in) throws IOException {
        for(int ignored=0;ignored<48;ignored++) {
            if(Integer.reverseBytes(in.readInt())!=MAGIC)throw new IOException("Unbekannte Druckerantwort.");
            int size=Integer.reverseBytes(in.readInt());
            if(size<4||size>65536)throw new IOException("Unbekannte Antwortlänge.");
            in.readInt();
            byte[] data=new byte[size];in.readFully(data);
            if(Integer.reverseBytes(in.readInt())!=checksum(data)||in.readUnsignedByte()!=3)
                throw new IOException("Fehler in der Druckerantwort.");
            if(data[0]!=PRINT||data[1]!=0)continue;
            if(data[2]!=0||data[3]!=0)throw new IOException("Der Drucker hat die Daten abgelehnt.");
            if(size==9)return;
        }
        throw new IOException("Keine Bestätigung.");
    }
    static void transmit(int[] argb,InputStream input,OutputStream out,Progress progress) throws IOException {
        if(argb.length!=PIXELS)throw new IOException("Falsches Format.");
        DataInputStream in=new DataInputStream(new BufferedInputStream(input));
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
                waitForBlock(in);
                progress.received(plane*BLOCKS+block+1,BLOCKS*3);
            }
        }
    }
}

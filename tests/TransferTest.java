package de.fridaprint.atelier;

import java.io.*;
import java.util.Arrays;
import java.nio.*;
import static de.fridaprint.atelier.Print5582.*;
public class TransferTest {
    static void check(boolean b){if(!b)throw new AssertionError();}
    public static void main(String[] args)throws Exception{
        check(checksum("123456789".getBytes("US-ASCII"))==0xd202d277);
        ByteArrayOutputStream acks=new ByteArrayOutputStream(),sent=new ByteArrayOutputStream();
        int[] pixels=new int[PIXELS];
        Arrays.fill(pixels,0xffffffff);pixels[0]=0xff0000ff;pixels[PIXELS-1]=0xffff0000;
        for(int i=0;i<18;i++)acks.write(frame(new byte[]{30,0,0,0,1,0,0,0,0}));
        int[] done={0};
        transmit(pixels,new ByteArrayInputStream(acks.toByteArray()),sent,(n,total)->{check(++done[0]==n&&total==18);});
        check(done[0]==18);
        ByteBuffer data=ByteBuffer.wrap(sent.toByteArray()).order(ByteOrder.LITTLE_ENDIAN);
        int n=0;
        while(data.remaining()>0){
            check(data.getInt()==0xddccbbaa);int len=data.getInt();check(data.getInt()==0);
            byte[] body=new byte[len];data.get(body);check(data.getInt()==checksum(body)&&data.get()==3);
            ByteBuffer payload=ByteBuffer.wrap(body).order(ByteOrder.LITTLE_ENDIAN);
            check(payload.getShort()==30);
            if(n==0){check(len==16&&payload.get()==-1&&payload.getInt()==860&&payload.getInt()==640&&payload.getInt()==1651200&&payload.get()==0);}
            else {
                int channel=(n-1)/6,index=(n-1)%6;
                check(payload.get()==channel+1&&payload.getInt()==index&&payload.getInt()==6&&payload.getInt()==index*BLOCK);
                check(payload.remaining()==Math.min(BLOCK,PIXELS-index*BLOCK));
                if(index==0)check((payload.get()&255)==(channel==2?0:255));
                if(index==5)check((body[len-1]&255)==(channel==0?0:255));
            }
            n++;
        }
        check(n==19);
        for(byte[] invalid:new byte[][]{new byte[0],frame(new byte[]{30,0,1,0,1,0,0,0,0}),new byte[17]}){
            try{transmit(pixels,new ByteArrayInputStream(invalid),new ByteArrayOutputStream(),(k,t)->{throw new AssertionError();});throw new AssertionError();}
            catch(IOException expected){}
        }
        System.out.println("OK: 1 header, 18 blocks, YMC order, rotation, CRC, offsets, error handling.");
    }
}

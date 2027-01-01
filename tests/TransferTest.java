package de.fridaprint.atelier;

import java.io.*;
import java.util.Arrays;
import java.nio.*;
import static de.fridaprint.atelier.Print5582.*;
public class TransferTest {
    static void check(boolean b){if(!b)throw new AssertionError();}
    public static void main(String[] args)throws Exception{
        int sun=0xffffcc39;
        for(Profile profile:Profile.values()){
            check(adjust(0xffffffff,profile)==0xffffffff);
            check(adjust(0xff000000,profile)==0xff000000);
            int last=0;
            for(int i=0;i<256;i++){
                int gray=adjust(0xff000000|i*0x010101,profile);
                int v=gray&255;
                check(gray==(0xff000000|v*0x010101)&&v>=last);
                last=v;
            }
            System.out.printf("%s: #%06X%n",profile.label,adjust(sun,profile)&0xffffff);
        }
        check(adjust(sun,Profile.ORIGINAL)==sun);
        check((adjust(0xff808080,Profile.LIGHT)&255)>128);
        int vivid=adjust(sun,Profile.VIVID),yellow=adjust(sun,Profile.YELLOW);
        check((yellow&0xff00)>(vivid&0xff00)&&(yellow&0xffff00ff)==(vivid&0xffff00ff));
        check(adjust(0xffff8030,Profile.YELLOW)==adjust(0xffff8030,Profile.VIVID));
        check((vivid&255)<(adjust(sun,Profile.LIGHT)&255));
        check(checksum("123456789".getBytes("US-ASCII"))==0xd202d277);
        ByteArrayOutputStream acks=new ByteArrayOutputStream(),sent=new ByteArrayOutputStream();
        int[] pixels=new int[PIXELS];
        Arrays.fill(pixels,0xffffffff);pixels[0]=0xff0000ff;pixels[PIXELS-1]=0xffff0000;
        byte[] ready=frame(new byte[]{8,0,0,0,0,0,0});
        byte[] ack=frame(new byte[]{30,0,0,0,1,0,0,0,0});
        byte[] success=frame(new byte[]{9,0,0,0,1,0});
        acks.write(ready);
        for(int i=0;i<18;i++)acks.write(ack);
        for(byte stage:new byte[]{2,3,4,5})acks.write(frame(new byte[]{9,0,0,0,3,stage}));
        byte[] withoutResult=acks.toByteArray();
        acks.write(success);
        StringBuilder phases=new StringBuilder();
        transmit(pixels,new ByteArrayInputStream(acks.toByteArray()),sent,new Progress(){
            int done;
            public void received(int n,int total){check(++done==n&&total==18);}
            public void phase(String message){check(done==18);phases.append(message.split(" ")[0]);}
        });
        check(phases.toString().equals("GelbMagentaCyanLaminieren"));
        ByteBuffer data=ByteBuffer.wrap(sent.toByteArray()).order(ByteOrder.LITTLE_ENDIAN);
        byte[] request=frame(new byte[]{8,0}),actual=new byte[request.length];
        data.get(actual);check(Arrays.equals(request,actual));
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
        for(int bit:new int[]{0,1,2,4,6,7,9,10,11,13,17}){
            int mask=1<<bit;
            byte[] status=frame(new byte[]{8,0,0,0,(byte)mask,(byte)(mask>>8),(byte)(mask>>16)});
            sent.reset();
            try{
                transmit(pixels,new ByteArrayInputStream(status),sent,(k,t)->{throw new AssertionError();});
                throw new AssertionError();
            }catch(PrinterFault fault){check(!fault.getMessage().isEmpty());}
            check(Arrays.equals(sent.toByteArray(),request));
        }
        check(!new Status(new byte[]{0,0,1},0).blocked());
        check(new Status(new byte[]{2,0,0},0).describe().contains("Fotopapier"));
        check(new Status(new byte[]{16,0,0},0).describe().contains("Papierstau"));
        check(new Status(new byte[]{-128,0,0},0).describe().contains("Akku"));
        byte[] corrupt=ack.clone();corrupt[13]^=1;
        for(byte[] invalid:new byte[][]{new byte[0],frame(new byte[]{30,0,1,0,1,0,0,0,0}),new byte[17],corrupt,
                frame(new byte[]{9,0,0,0,0,2,0,0}),frame(new byte[]{9,0,0,0,0,0}),success}){
            ByteArrayOutputStream incoming=new ByteArrayOutputStream();
            incoming.write(ready);incoming.write(invalid);
            try{transmit(pixels,new ByteArrayInputStream(incoming.toByteArray()),new ByteArrayOutputStream(),(k,t)->{throw new AssertionError();});throw new AssertionError();}
            catch(IOException expected){}
        }
        for(byte[] end:new byte[][]{new byte[0],frame(new byte[]{9,0,0,0,1,1}),frame(new byte[]{9,0,0,0,0,16,0,0})}){
            ByteArrayOutputStream incoming=new ByteArrayOutputStream();
            incoming.write(withoutResult);incoming.write(end);
            try{transmit(pixels,new ByteArrayInputStream(incoming.toByteArray()),new ByteArrayOutputStream(),(k,t)->{});throw new AssertionError();}
            catch(IOException expected){}
        }
        System.out.println("OK: Status, preflight, 18 blocks, YMC, rotation, CRC, offsets, phases, result and errors.");
    }
}

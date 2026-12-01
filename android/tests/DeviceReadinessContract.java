package org.teachmate.offline;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

public final class DeviceReadinessContract {
    private static int checks;
    static void check(boolean condition,String message){if(!condition)throw new AssertionError(message);checks++;}
    interface Action{void run()throws Exception;}
    static void refuse(Action task)throws Exception{try{task.run();}catch(IOException|IllegalArgumentException e){checks++;return;}throw new AssertionError("Expected refusal");}
    static byte[] fixture(){
        byte[] payload="SYNTHETIC HEADER ONLY - NOT MODEL WEIGHTS\n".getBytes(StandardCharsets.US_ASCII);
        ByteBuffer b=ByteBuffer.allocate(24+payload.length).order(ByteOrder.LITTLE_ENDIAN);
        b.put(new byte[]{'G','G','U','F'}).putInt(3).putLong(4).putLong(2).put(payload);return b.array();
    }
    static final String HASH="c400cca8e38f51da4db6179d82150b54b7a531ca9f67f21b8527a1b7ca35dee1";
    static DeviceReadiness.Profile profile(long ram,boolean lowMemory,boolean saver,int battery,boolean charging,int thermal){
        return new DeviceReadiness.Profile("Synthetic\nMaker","Device","arm64-v8a",35,8,true,8L<<30,ram,128L<<20,false,lowMemory,256,256L<<20,10L<<30,battery,charging,saver,thermal);
    }
    static DeviceReadiness.Candidate inspect(byte[] data,String expected)throws Exception{return DeviceReadiness.inspect(new ByteArrayInputStream(data),expected,()->false);}
    public static void main(String[] args)throws Exception{
        DeviceReadiness.Profile ideal=profile(4L<<30,false,false,75,false,0);
        check(ideal.baselineAllowed(),"safe baseline");check(!profile(-1,false,false,75,false,0).baselineAllowed(),"unknown memory");
        check(!profile(31L<<20,false,false,75,false,0).baselineAllowed(),"available memory guard");
        check(!profile(4L<<30,true,false,75,false,0).baselineAllowed(),"low memory");
        check(!profile(4L<<30,false,true,75,false,0).baselineAllowed(),"power saver");
        check(!profile(4L<<30,false,false,19,false,0).baselineAllowed(),"low battery");
        check(profile(4L<<30,false,false,19,true,0).baselineAllowed(),"charging");
        for(int t=3;t<=6;t++)check(!profile(4L<<30,false,false,75,false,t).baselineAllowed(),"thermal guard "+t);
        check(profile(4L<<30,false,false,75,false,-1).thermal==-1,"unknown status remains unknown");
        check(ideal.manufacturer.equals("Synthetic?Maker"),"control stripped");
        check(DeviceReadiness.safeLabel("x".repeat(200)).length()==160,"bounded label");
        check(DeviceReadiness.expectedDigest(HASH.toUpperCase(java.util.Locale.ROOT)).equals(HASH),"case insensitive checksum");
        for(String invalid:new String[]{"", "a".repeat(63),"z".repeat(64),"a".repeat(65)," "+HASH,HASH+"\n"})refuse(()->DeviceReadiness.expectedDigest(invalid));
        byte[] raw=fixture();DeviceReadiness.Candidate valid=inspect(raw,HASH);
        check(valid.bytes==66&&valid.tensors==4&&valid.metadataEntries==2&&valid.sha256.equals(HASH)&&valid.digestMatches,"known independent fixture digest");
        check(!inspect(raw,"0".repeat(64)).digestMatches,"mismatch distinguished");
        for(int i=0;i<=24;i++){byte[] shortened=Arrays.copyOf(raw,i);refuse(()->inspect(shortened,HASH));}
        for(int offset:new int[]{0,1,2,3,4,5,6,7}){
            byte[] bad=raw.clone();bad[offset]=(byte)(bad[offset]+1);refuse(()->inspect(bad,HASH));
        }
        for(long count:new long[]{0,-1,1_000_001,Long.MAX_VALUE}){
            byte[] bad=raw.clone();ByteBuffer.wrap(bad).order(ByteOrder.LITTLE_ENDIAN).putLong(8,count);refuse(()->inspect(bad,HASH));
        }
        for(long count:new long[]{0,-1,100_001,Long.MAX_VALUE}){
            byte[] bad=raw.clone();ByteBuffer.wrap(bad).order(ByteOrder.LITTLE_ENDIAN).putLong(16,count);refuse(()->inspect(bad,HASH));
        }
        check(DeviceReadiness.inspect(new ByteArrayInputStream(raw),HASH,()->false,raw.length).digestMatches,"exact byte cap");
        refuse(()->DeviceReadiness.inspect(new ByteArrayInputStream(raw),HASH,()->false,raw.length-1));
        refuse(()->DeviceReadiness.inspect(new ByteArrayInputStream(raw),HASH,()->true));
        AtomicInteger reads=new AtomicInteger();
        refuse(()->DeviceReadiness.inspect(new ByteArrayInputStream(raw),HASH,()->reads.incrementAndGet()>4));
        InputStream zeroRead=new InputStream(){public int read(){return 0;}public int read(byte[] b,int o,int l){return 0;}};
        refuse(()->DeviceReadiness.inspect(zeroRead,HASH,()->false));
        byte[] changed=raw.clone();changed[65]^=1;check(!inspect(changed,HASH).digestMatches,"entire file hashed");
        // Real deterministic fixed-work measurement; do not treat timing as device acceptance.
        DeviceReadiness.Baseline baseline=DeviceReadiness.baseline(()->false,System::nanoTime);
        check(baseline.checksum==1496776665L,"Python-independent kernel checksum");
        check(DeviceReadiness.MACS_PER_SAMPLE==16_777_216L,"exact workload");
        long[] elapsed=baseline.elapsedNanos();check(elapsed.length==3,"three samples");
        for(long n:elapsed)check(n>0&&n<=6_000_000_000L,"bounded sample");
        elapsed[0]=0;check(baseline.elapsedNanos()[0]>0,"immutable result");
        refuse(()->DeviceReadiness.baseline(()->true,System::nanoTime));
        AtomicInteger polls=new AtomicInteger();refuse(()->DeviceReadiness.baseline(()->polls.incrementAndGet()>10,System::nanoTime));
        AtomicLong clock=new AtomicLong();refuse(()->DeviceReadiness.baseline(()->false,()->clock.getAndAdd(7_000_000_000L)));
        String report=new String(DeviceReadiness.report(ideal,baseline,valid),StandardCharsets.UTF_8);
        check(report.contains("\"inferenceExecuted\":false")&&report.contains("\"runtimeCompatibilityVerified\":false"),"honest report");
        check(report.contains(HASH)&&report.contains("\"expectedDigestMatched\":true"),"exact digest");
        String initial=new String(DeviceReadiness.report(ideal,null,null),StandardCharsets.UTF_8);
        check(initial.contains("\"cpuBaseline\":null,\"candidate\":null"),"no invented results");
        check(!report.contains("SYNTHETIC HEADER ONLY")&&!report.contains("file://")&&!report.contains("serial"),"no payload or identifier");
        if(args.length==1){Path dir=Path.of(args[0]);Files.createDirectories(dir);Files.write(dir.resolve("synthetic-model-header.gguf"),raw);Files.write(dir.resolve("synthetic-device-evidence.json"),DeviceReadiness.report(ideal,baseline,valid));}
        System.out.println("PASS DeviceReadinessContract "+checks+" checks; deterministic baseline checksum "+baseline.checksum);
    }
}

package org.teachmate.offline;

import java.io.IOException;
import java.io.InputStream;
import java.io.InterruptedIOException;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.LongSupplier;

/** Bounded, local feasibility evidence. Neither the CPU kernel nor file inspection runs a model. */
public final class DeviceReadiness {
    public static final int ROWS=512, WIDTH=256, PASSES=128, SAMPLES=3;
    public static final long MACS_PER_SAMPLE=(long)ROWS*WIDTH*PASSES;
    public static final long MAX_MODEL_BYTES=4L*1024*1024*1024;
    private static final long CPU_LIMIT_NS=6_000_000_000L;
    private DeviceReadiness(){}

    public static final class Profile {
        public final String manufacturer,model,abis;
        public final int api,processors,heapClassMiB,batteryPercent,thermal;
        public final boolean process64,lowRam,lowMemory,powerSave,charging;
        public final long totalRam,availableRam,memoryThreshold,heapMax,freeStorage;
        public Profile(String manufacturer,String model,String abis,int api,int processors,boolean process64,
            long totalRam,long availableRam,long memoryThreshold,boolean lowRam,boolean lowMemory,int heapClassMiB,long heapMax,
            long freeStorage,int batteryPercent,boolean charging,boolean powerSave,int thermal){
            this.manufacturer=safeLabel(manufacturer);this.model=safeLabel(model);this.abis=safeLabel(abis);
            if(api<1||processors<1||totalRam< -1||availableRam< -1||memoryThreshold< -1||heapClassMiB< -1||
                heapMax< -1||freeStorage< -1||batteryPercent< -1||batteryPercent>100||thermal< -1||thermal>6)
                throw new IllegalArgumentException("Invalid device metrics");
            this.api=api;this.processors=processors;this.process64=process64;this.totalRam=totalRam;this.availableRam=availableRam;
            this.memoryThreshold=memoryThreshold;this.lowRam=lowRam;this.lowMemory=lowMemory;this.heapClassMiB=heapClassMiB;
            this.heapMax=heapMax;this.freeStorage=freeStorage;this.batteryPercent=batteryPercent;this.charging=charging;
            this.powerSave=powerSave;this.thermal=thermal;
        }
        /** A safety guard, not a model suitability classification. Unknown telemetry never implies suitability. */
        public boolean baselineAllowed(){return !lowMemory&&availableRam>=32L*1024*1024&&!powerSave
            &&(thermal<0||thermal<3)&&(batteryPercent<0||batteryPercent>=20||charging);}
    }
    static String safeLabel(String value){
        if(value==null)return "unavailable";
        StringBuilder b=new StringBuilder();
        for(int i=0;i<value.length()&&b.length()<160;i++){
            char c=value.charAt(i);
            if(c>=32&&c<=126)b.append(c);else b.append('?');
        }
        String s=b.toString().trim();return s.isEmpty()?"unavailable":s;
    }
    public static final class Baseline {
        private final long[] elapsed;
        public final long checksum;
        Baseline(long[] elapsed,long checksum){this.elapsed=elapsed.clone();this.checksum=checksum;}
        public long[] elapsedNanos(){return elapsed.clone();}
    }
    private static void check(BooleanSupplier stop)throws InterruptedIOException{
        if(Thread.currentThread().isInterrupted()||stop.getAsBoolean())throw new InterruptedIOException("Operation stopped");
    }
    private static void budget(BooleanSupplier stop,LongSupplier clock,long start)throws IOException{
        check(stop);
        long elapsed=clock.getAsLong()-start;
        if(elapsed<0||elapsed>CPU_LIMIT_NS)throw new IOException("CPU baseline time budget exceeded");
    }
    /** Single-thread Java int8 dot-product baseline: fixed work, warmup, three independent elapsed samples. */
    public static Baseline baseline(BooleanSupplier stop,LongSupplier clock)throws IOException{
        check(stop);long start=clock.getAsLong();
        byte[] matrix=new byte[ROWS*WIDTH],vec=new byte[WIDTH];
        for(int i=0;i<matrix.length;i++)matrix[i]=(byte)((i*31+(i>>>8)*17)%255-127);
        kernel(matrix,vec,4,stop,clock,start);
        long[] samples=new long[SAMPLES];long checksum=0;
        for(int s=0;s<SAMPLES;s++){
            budget(stop,clock,start);long begin=clock.getAsLong();
            long output=kernel(matrix,vec,PASSES,stop,clock,start);
            long elapsed=clock.getAsLong()-begin;
            if(elapsed<=0)throw new IOException("Invalid CPU timing");
            if(s>0&&output!=checksum)throw new IOException("CPU baseline checksum changed");
            checksum=output;samples[s]=elapsed;
        }
        budget(stop,clock,start);
        return new Baseline(samples,checksum);
    }
    private static long kernel(byte[] matrix,byte[] vec,int passes,BooleanSupplier stop,LongSupplier clock,long start)throws IOException{
        long checkSum=0;
        for(int round=0;round<passes;round++){
            budget(stop,clock,start);
            for(int j=0;j<WIDTH;j++)vec[j]=(byte)((j*17+round*13)%255-127);
            for(int row=0;row<ROWS;row++){
                int sum=0,offset=row*WIDTH;
                for(int j=0;j<WIDTH;j++)sum+=matrix[offset+j]*vec[j];
                checkSum+=(long)sum*(row+1);
            }
        }
        return checkSum;
    }
    public static final class Candidate {
        public final long bytes,tensors,metadataEntries;
        public final String sha256;
        public final boolean digestMatches;
        private Candidate(long bytes,long tensors,long metadataEntries,String sha256,boolean digestMatches){
            this.bytes=bytes;this.tensors=tensors;this.metadataEntries=metadataEntries;this.sha256=sha256;this.digestMatches=digestMatches;
        }
    }
    public static String expectedDigest(String raw){
        if(raw==null||!raw.matches("[0-9a-fA-F]{64}"))throw new IllegalArgumentException("Enter a trusted 64-character SHA-256");
        return raw.toLowerCase(Locale.ROOT);
    }
    public static Candidate inspect(InputStream input,String expected,BooleanSupplier stop)throws IOException{
        return inspect(input,expected,stop,MAX_MODEL_BYTES);
    }
    static Candidate inspect(InputStream input,String expected,BooleanSupplier stop,long limit)throws IOException{
        String wanted=expectedDigest(expected);
        if(limit<25||limit>MAX_MODEL_BYTES)throw new IllegalArgumentException("Invalid byte budget");
        check(stop);
        byte[] header=new byte[24];int pos=0;
        while(pos<header.length){
            check(stop);int n=input.read(header,pos,header.length-pos);if(n<=0)throw new IOException("Truncated GGUF header");pos+=n;
        }
        check(stop);
        if(header[0]!='G'||header[1]!='G'||header[2]!='U'||header[3]!='F'||header[4]!=3||header[5]!=0||header[6]!=0||header[7]!=0)
            throw new IOException("Only little-endian GGUF v3 headers are supported");
        long tensors=le64(header,8),metadata=le64(header,16);
        if(tensors<1||tensors>1_000_000||metadata<1||metadata>100_000)throw new IOException("Unsupported GGUF header counts");
        final MessageDigest digest;
        try{digest=MessageDigest.getInstance("SHA-256");}catch(java.security.NoSuchAlgorithmException e){throw new IllegalStateException(e);}
        digest.update(header);long total=header.length;byte[] buffer=new byte[65536];
        for(;;){
            check(stop);
            // Read at most one byte beyond the limit to distinguish exact-limit EOF from oversize.
            int n=input.read(buffer,0,(int)Math.min(buffer.length,limit-total+1));
            check(stop);
            if(n<0)break;
            if(n==0||n>limit-total)throw new IOException("Empty read or model exceeds byte budget");
            digest.update(buffer,0,n);total+=n;
        }
        if(total==header.length)throw new IOException("Missing GGUF payload");
        StringBuilder hex=new StringBuilder(64);
        for(byte b:digest.digest())hex.append("0123456789abcdef".charAt((b>>>4)&15)).append("0123456789abcdef".charAt(b&15));
        String actual=hex.toString();
        return new Candidate(total,tensors,metadata,actual,actual.equals(wanted));
    }
    private static long le64(byte[] b,int at){
        long v=0;for(int i=0;i<8;i++)v|=((long)b[at+i]&255L)<<(8*i);return v;
    }
    private static void str(StringBuilder b,String key,String value){QuizDraft.quote(b,key);b.append(':');QuizDraft.quote(b,value);}
    private static void num(StringBuilder b,String key,long value){QuizDraft.quote(b,key);b.append(':').append(value);}
    private static void bool(StringBuilder b,String key,boolean value){QuizDraft.quote(b,key);b.append(':').append(value);}
    public static byte[] report(Profile p,Baseline baseline,Candidate candidate){
        StringBuilder b=new StringBuilder(1100);
        b.append("{\"schemaVersion\":1,\"kind\":\"teachmate-device-feasibility\",\"inferenceExecuted\":false,\"profile\":{");
        str(b,"manufacturer",p.manufacturer);b.append(',');str(b,"model",p.model);b.append(',');str(b,"supportedAbis",p.abis);
        b.append(',');num(b,"androidApi",p.api);b.append(',');num(b,"logicalProcessors",p.processors);b.append(',');bool(b,"process64Bit",p.process64);
        b.append(',');num(b,"totalRamBytes",p.totalRam);b.append(',');num(b,"availableRamBytes",p.availableRam);b.append(',');num(b,"memoryThresholdBytes",p.memoryThreshold);
        b.append(',');bool(b,"lowRamDevice",p.lowRam);b.append(',');bool(b,"lowMemory",p.lowMemory);b.append(',');num(b,"heapClassMiB",p.heapClassMiB);
        b.append(',');num(b,"javaHeapMaxBytes",p.heapMax);b.append(',');num(b,"appVolumeFreeBytes",p.freeStorage);b.append(',');num(b,"batteryPercent",p.batteryPercent);
        b.append(',');bool(b,"charging",p.charging);b.append(',');bool(b,"powerSave",p.powerSave);b.append(',');num(b,"thermalStatus",p.thermal);b.append("},\"cpuBaseline\":");
        if(baseline==null)b.append("null");
        else{
            b.append("{\"workload\":\"java-int8-dot-product-v1\",\"macsPerSample\":").append(MACS_PER_SAMPLE)
                .append(",\"elapsedNanoseconds\":[");
            long[] elapsed=baseline.elapsedNanos();for(int i=0;i<elapsed.length;i++){if(i>0)b.append(',');b.append(elapsed[i]);}
            b.append("],\"checksum\":").append(baseline.checksum).append('}');
        }
        b.append(",\"candidate\":");
        if(candidate==null)b.append("null");
        else{
            b.append("{\"format\":\"gguf-v3-little-endian-header-only\",\"fileBytes\":").append(candidate.bytes)
                .append(",\"tensorCount\":").append(candidate.tensors).append(",\"metadataEntryCount\":").append(candidate.metadataEntries).append(',');
            str(b,"sha256",candidate.sha256);b.append(',');bool(b,"expectedDigestMatched",candidate.digestMatches);
            b.append(",\"runtimeCompatibilityVerified\":false}");
        }
        b.append("}\n");return b.toString().getBytes(StandardCharsets.UTF_8);
    }
}

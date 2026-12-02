package org.teachmate.offline;

import java.io.*;
import java.nio.file.*;
import java.util.function.BooleanSupplier;

/** Research-only pinned model storage. No model is approved for inference. */
public final class ModelCandidateStore {
    static final long RESERVE=128L*1024*1024;
    public static final class Pin {
        public final String label,id,digest;
        public final long bytes;
        Pin(String label,String id,String digest,long bytes){
            if(!id.matches("[a-z0-9-]+")||bytes<25||bytes>DeviceReadiness.MAX_MODEL_BYTES)throw new IllegalArgumentException("Invalid pin");
            this.label=label;this.id=id;this.digest=DeviceReadiness.expectedDigest(digest);this.bytes=bytes;
        }
    }
    public static final Pin[] catalog(){
        return new Pin[]{
            new Pin("Qwen3 0.6B Q8_0 (quality gate failed)","qwen3-06b-q8","9465e63a22add5354d9bb4b99e90117043c7124007664907259bd16d043bb031",639446688L),
            new Pin("Qwen3 1.7B Q4_K_M (quality gate failed)","qwen3-17b-q4","d2387ca2dbfee2ffabce7120d3770dadca0b293052bc2f0e138fdc940d9bc7b5",1282439264L)
        };
    }
    private final File directory;
    public ModelCandidateStore(File directory){this.directory=directory;}
    private File file(Pin pin){return new File(directory,pin.id+".gguf");}
    private void prepare()throws IOException{
        if(!directory.isDirectory()&&!directory.mkdirs())throw new IOException("Private storage unavailable");
        File[] stale=directory.listFiles((d,n)->n.startsWith("import-")&&n.endsWith(".part"));
        if(stale==null)throw new IOException("Private storage unavailable");
        for(File f:stale)Files.deleteIfExists(f.toPath());
    }
    public synchronized boolean present(Pin pin){return file(pin).isFile();}
    public synchronized void remove(Pin pin)throws IOException{prepare();Files.deleteIfExists(file(pin).toPath());}
    public synchronized boolean verify(Pin pin,BooleanSupplier stop)throws IOException{
        prepare();File f=file(pin);
        if(!f.isFile()||f.length()!=pin.bytes)return false;
        try(InputStream in=new FileInputStream(f)){
            DeviceReadiness.Candidate result=DeviceReadiness.inspect(in,pin.digest,stop,pin.bytes);
            return result.digestMatches&&result.bytes==pin.bytes;
        }
    }
    public synchronized void install(Pin pin,InputStream source,BooleanSupplier stop)throws IOException{
        prepare();
        if(directory.getUsableSpace()<pin.bytes+RESERVE)throw new IOException("Insufficient private storage");
        File part=File.createTempFile("import-",".part",directory);
        try{
            try(FileOutputStream out=new FileOutputStream(part)){
                InputStream tee=new FilterInputStream(source){
                    @Override public int read(byte[] b,int off,int len)throws IOException{
                        int n=in.read(b,off,len);if(n>0)out.write(b,off,n);return n;
                    }
                };
                DeviceReadiness.Candidate result=DeviceReadiness.inspect(tee,pin.digest,stop,pin.bytes);
                if(!result.digestMatches||result.bytes!=pin.bytes)throw new IOException("Model size or checksum mismatch");
                out.getFD().sync();
            }
            if(stop.getAsBoolean())throw new InterruptedIOException("Cancelled");
            Files.move(part.toPath(),file(pin).toPath(),StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
        }finally{Files.deleteIfExists(part.toPath());}
    }
}

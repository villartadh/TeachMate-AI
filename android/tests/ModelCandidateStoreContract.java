package org.teachmate.offline;
import java.io.*;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.Arrays;

public final class ModelCandidateStoreContract {
    private static void ok(boolean b){if(!b)throw new AssertionError("Model store contract");}
    private static void reject(IO action)throws Exception{try{action.run();throw new AssertionError("Expected rejection");}catch(IOException expected){}}
    private interface IO{void run()throws Exception;}
    public static void main(String[] args)throws Exception{
        Path dir=Files.createTempDirectory("model-store-test");
        try{
            byte[] bytes=new byte[100];bytes[0]='G';bytes[1]='G';bytes[2]='U';bytes[3]='F';bytes[4]=3;bytes[8]=1;bytes[16]=1;
            StringBuilder hash=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(bytes))hash.append(String.format("%02x",b&255));
            ModelCandidateStore.Pin pin=new ModelCandidateStore.Pin("synthetic","test",hash.toString(),bytes.length);
            ModelCandidateStore store=new ModelCandidateStore(dir.toFile());
            ok(!store.present(pin));ok(!store.verify(pin,()->false));
            store.install(pin,new ByteArrayInputStream(bytes),()->false);
            ok(store.present(pin));ok(store.verify(pin,()->false));
            byte[] bad=bytes.clone();bad[99]=1;
            reject(()->store.install(pin,new ByteArrayInputStream(bad),()->false));
            reject(()->store.install(pin,new ByteArrayInputStream(Arrays.copyOf(bytes,99)),()->false));
            reject(()->store.install(pin,new ByteArrayInputStream(Arrays.copyOf(bytes,101)),()->false));
            reject(()->store.install(pin,new ByteArrayInputStream(bytes),()->true));
            ok(store.verify(pin,()->false));try(java.util.stream.Stream<Path> files=Files.list(dir)){ok(files.count()==1);}
            Files.write(dir.resolve("test.gguf"),bad);ok(!store.verify(pin,()->false));
            Files.write(dir.resolve("import-orphan.part"),bytes);
            store.remove(pin);ok(!store.present(pin));ok(!Files.exists(dir.resolve("import-orphan.part")));
            ok(ModelCandidateStore.catalog().length==2);
            System.out.println("PASS pinned model store contracts");
        }finally{try(java.util.stream.Stream<Path> paths=Files.list(dir)){for(Path p:paths.toArray(Path[]::new))Files.deleteIfExists(p);}Files.deleteIfExists(dir);}
    }
}

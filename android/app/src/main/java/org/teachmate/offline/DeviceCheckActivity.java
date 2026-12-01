package org.teachmate.offline;

import android.app.Activity;
import android.app.ActivityManager;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.graphics.Color;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.os.StatFs;
import android.text.InputFilter;
import android.text.InputType;
import android.view.View;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.InputStream;
import java.io.OutputStream;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

/** Isolated device evidence screen. Does not receive or access the teaching draft or library. */
public final class DeviceCheckActivity extends Activity {
    private static final int PICK=201,SAVE=202,BASELINE=203,HASH=204,WRITE=205;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private int pending,working;
    private AtomicBoolean stop;
    private String expected;
    private byte[] pendingReport;
    private DeviceReadiness.Profile profile;
    private DeviceReadiness.Baseline baseline;
    private DeviceReadiness.Candidate candidate;
    private TextView profileView,baselineView,candidateView,status;
    private EditText sha;
    private Button refresh,run,inspect,save,cancel,close;
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setSaveEnabled(false);
        LinearLayout form=new LinearLayout(this);form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(18),dp(14),dp(18),dp(24));form.setSaveEnabled(false);
        form.setFocusableInTouchMode(true);form.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
        form.setBackgroundColor(Color.rgb(245,248,250));scroll.addView(form);
        scroll.setOnApplyWindowInsetsListener((v,insets)->{
            if(Build.VERSION.SDK_INT>=30){
                android.graphics.Insets bars=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
                v.setPadding(bars.left,bars.top,bars.right,bars.bottom);
            }else v.setPadding(insets.getSystemWindowInsetLeft(),insets.getSystemWindowInsetTop(),insets.getSystemWindowInsetRight(),insets.getSystemWindowInsetBottom());
            return insets;
        });
        TextView title=label(form,"Offline AI device check",24);title.setTextColor(Color.rgb(13,83,87));if(Build.VERSION.SDK_INT>=28)title.setAccessibilityHeading(true);
        label(form,"Feasibility evidence only. No model is loaded or run. Manual teaching tools remain available. A short Java CPU baseline is not token throughput or model performance.",15);
        close=button(form,"Return to teaching tools",this::finish);
        status=label(form,"No operation running.",15);status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        cancel=button(form,"Cancel operation",this::requestStop);
        label(form,"Device profile (current snapshot)",20);profileView=label(form,"",16);
        refresh=button(form,"Refresh device profile",()->{profile=readProfile();render();report("Device profile refreshed.");});
        label(form,"Short CPU baseline",20);
        label(form,"Single-thread fixed int8 dot products; three timings. Stops on cancellation, resource guard or six-second work budget. Run on a cool device, not during class.",14);
        baselineView=label(form,"",16);run=button(form,"Run short CPU baseline",this::runBaseline);
        label(form,"Optional model file integrity check",20);
        label(form,"Enter a trusted SHA-256 from the model publisher, then select a local GGUF v3 little-endian file (up to 4 GiB). Reads the header and hashes the entire file; does not parse tensors, verify license/authenticity or predict compatibility. A matching digest only proves bytes match the supplied checksum.",14);
        sha=new EditText(this);sha.setHint("Expected SHA-256 (64 hex characters)");sha.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        sha.setSingleLine(true);sha.setFilters(new InputFilter[]{new InputFilter.LengthFilter(64)});sha.setSaveEnabled(false);
        sha.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);form.addView(sha);
        inspect=button(form,"Inspect local GGUF candidate",this::pick);
        candidateView=label(form,"",16);
        label(form,"Report contains device model, aggregate hardware/health metrics and optional CPU timings and file digest. It excludes account/device serial, teaching content, file path/name and URI. Review before sharing; no automatic save or upload.",14);
        save=button(form,"Save device evidence (.json)",this::saveReport);
        setContentView(scroll);form.requestFocus();
        profile=readProfile();render();
    }
    private int dp(int v){return Math.round(v*getResources().getDisplayMetrics().density);}
    private TextView label(LinearLayout parent,String s,int size){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(Color.rgb(28,43,54));t.setPadding(0,dp(6),0,dp(6));t.setSaveEnabled(false);parent.addView(t);return t;}
    private Button button(LinearLayout parent,String name,Runnable click){Button b=new Button(this);b.setText(name);b.setAllCaps(false);b.setMinHeight(dp(48));b.setOnClickListener(v->click.run());parent.addView(b);return b;}
    private DeviceReadiness.Profile readProfile(){
        ActivityManager am=(ActivityManager)getSystemService(Context.ACTIVITY_SERVICE);
        ActivityManager.MemoryInfo memory=new ActivityManager.MemoryInfo();
        long total=-1,available=-1,threshold=-1,storage=-1;int heapClass=-1,battery=-1,thermal=-1;boolean lowRam=false,lowMemory=false,charging=false,powerSave=false;
        try{if(am!=null){am.getMemoryInfo(memory);total=memory.totalMem;available=memory.availMem;threshold=memory.threshold;lowRam=am.isLowRamDevice();lowMemory=memory.lowMemory;heapClass=am.getMemoryClass();}}catch(RuntimeException ignored){}
        try{storage=new StatFs(getNoBackupFilesDir().getAbsolutePath()).getAvailableBytes();}catch(RuntimeException ignored){}
        try{
            Intent info=registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if(info!=null){int level=info.getIntExtra(BatteryManager.EXTRA_LEVEL,-1),scale=info.getIntExtra(BatteryManager.EXTRA_SCALE,-1),state=info.getIntExtra(BatteryManager.EXTRA_STATUS,-1);
                if(level>=0&&scale>0&&level<=scale)battery=(int)((100L*level)/scale);
                charging=state==BatteryManager.BATTERY_STATUS_CHARGING||state==BatteryManager.BATTERY_STATUS_FULL;}
        }catch(RuntimeException ignored){}
        PowerManager power=(PowerManager)getSystemService(Context.POWER_SERVICE);
        try{if(power!=null){powerSave=power.isPowerSaveMode();if(Build.VERSION.SDK_INT>=29)thermal=power.getCurrentThermalStatus();}}catch(RuntimeException ignored){}
        if(thermal<0||thermal>6)thermal=-1;
        return new DeviceReadiness.Profile(Build.MANUFACTURER,Build.MODEL,String.join(", ",Build.SUPPORTED_ABIS),
            Build.VERSION.SDK_INT,Runtime.getRuntime().availableProcessors(),android.os.Process.is64Bit(),
            total,available,threshold,lowRam,lowMemory,heapClass,Runtime.getRuntime().maxMemory(),storage,battery,charging,powerSave,thermal);
    }
    private static String bytes(long n){return n<0?"unavailable":String.format(Locale.ROOT,"%.1f MiB",n/(1024d*1024d));}
    private static String thermal(int n){return n<0?"unavailable":new String[]{"none","light","moderate","severe","critical","emergency","shutdown"}[n];}
    private void render(){
        profileView.setText(profile.manufacturer+" "+profile.model+"\nAndroid API "+profile.api+" · "+profile.abis+"\nProcess "+(profile.process64?"64-bit":"32-bit")+" · "+profile.processors+" logical CPUs\nRAM total "+bytes(profile.totalRam)+" · available "+bytes(profile.availableRam)+"\nLow-memory threshold "+bytes(profile.memoryThreshold)+" · low RAM "+profile.lowRam+" · low memory "+profile.lowMemory+"\nJava heap class "+(profile.heapClassMiB<0?"unavailable":profile.heapClassMiB+" MiB")+" · max "+bytes(profile.heapMax)+"\nApp-volume free storage "+bytes(profile.freeStorage)+"\nBattery "+(profile.batteryPercent<0?"unavailable":profile.batteryPercent+"%")+(profile.charging?" (charging)":"")+" · power saver "+profile.powerSave+"\nThermal status: "+thermal(profile.thermal));
        if(baseline==null)baselineView.setText("Not measured.");
        else{long[] times=baseline.elapsedNanos();baselineView.setText(String.format(Locale.ROOT,"CPU baseline completed: %.2f / %.2f / %.2f ms per %,d multiply-accumulates.\nChecksum: %d. Not inference speed.",times[0]/1e6,times[1]/1e6,times[2]/1e6,DeviceReadiness.MACS_PER_SAMPLE,baseline.checksum));}
        candidateView.setText(candidate==null?"No candidate inspected.":(candidate.digestMatches?"Digest matched supplied SHA-256.":"Digest mismatch — do not use this file.")+"\nGGUF v3 header only · "+candidate.bytes+" bytes\nTensor count claim "+candidate.tensors+" · metadata count claim "+candidate.metadataEntries+"\nSHA-256 "+candidate.sha256+"\nRuntime compatibility and license NOT verified.");
        boolean idle=pending==0&&working==0;
        refresh.setEnabled(idle);run.setEnabled(idle);inspect.setEnabled(idle);sha.setEnabled(idle);save.setEnabled(idle);close.setEnabled(idle);
        cancel.setEnabled(working==BASELINE||working==HASH);
    }
    private void report(String s){status.setText(s);}
    private boolean active(){return !isDestroyed()&&!isFinishing();}
    private boolean busy(){return pending!=0||working!=0;}
    private void requestStop(){if(stop!=null&&(working==BASELINE||working==HASH)){stop.set(true);report("Stopping at the next work or read boundary…");}}
    private AtomicBoolean begin(int kind){working=kind;stop=new AtomicBoolean();render();return stop;}
    private void done(String s){working=0;stop=null;render();report(s);}
    private boolean guard(){
        if(Thread.currentThread().isInterrupted())return true;
        ActivityManager am=(ActivityManager)getSystemService(Context.ACTIVITY_SERVICE);
        PowerManager power=(PowerManager)getSystemService(Context.POWER_SERVICE);
        try{
            if(am!=null){ActivityManager.MemoryInfo memory=new ActivityManager.MemoryInfo();am.getMemoryInfo(memory);if(memory.lowMemory||memory.availMem<32L*1024*1024)return true;}
            if(power!=null&&(power.isPowerSaveMode()||(Build.VERSION.SDK_INT>=29&&power.getCurrentThermalStatus()>=3)))return true;
        }catch(RuntimeException unavailable){return true;}
        return false;
    }
    private void runBaseline(){
        if(busy())return;profile=readProfile();baseline=null;render();
        if(!profile.baselineAllowed()){report("CPU baseline not started: low memory, battery, power saver or thermal guard.");return;}
        AtomicBoolean token=begin(BASELINE);report("Running short CPU baseline…");
        worker.execute(()->{
            DeviceReadiness.Baseline result=null;
            try{
                // Check costly Android service telemetry at most once per 100ms, not on each pass.
                final long[] next={0};final boolean[] unsafe={false};
                result=DeviceReadiness.baseline(()->{long now=System.nanoTime();if(now>=next[0]){next[0]=now+100_000_000L;unsafe[0]=guard();}return token.get()||unsafe[0];},System::nanoTime);
            }catch(Exception ignored){}
            final DeviceReadiness.Baseline measured=result;
            runOnUiThread(()->{if(active()){profile=readProfile();baseline=token.get()?null:measured;done(baseline==null?"CPU baseline stopped or unavailable; no timing result saved.":"CPU baseline complete; not model inference.");}});
        });
    }
    private Intent picker(String action,String type){return new Intent(action).setType(type).addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_LOCAL_ONLY,true);}
    private void launchPicker(int request,Intent i){pending=request;render();try{startActivityForResult(i,request);}catch(ActivityNotFoundException|SecurityException e){pending=0;pendingReport=null;expected=null;render();report("Local document picker unavailable.");}}
    private void pick(){
        if(busy())return;
        try{expected=DeviceReadiness.expectedDigest(sha.getText().toString());}catch(IllegalArgumentException e){sha.setError(e.getMessage());report("Enter a valid trusted SHA-256 first.");return;}
        launchPicker(PICK,picker(Intent.ACTION_OPEN_DOCUMENT,"*/*"));
    }
    private void saveReport(){if(busy())return;pendingReport=DeviceReadiness.report(profile,baseline,candidate);
        launchPicker(SAVE,picker(Intent.ACTION_CREATE_DOCUMENT,"application/json").putExtra(Intent.EXTRA_TITLE,"teachmate-device-evidence.json"));}
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if((request!=PICK&&request!=SAVE)||request!=pending)return;
        pending=0;Uri uri=data==null?null:data.getData();String wanted=expected;expected=null;byte[] payload=pendingReport;pendingReport=null;
        if(result!=RESULT_OK||uri==null){render();report("Device evidence file operation cancelled.");return;}
        if(!"content".equals(uri.getScheme())||(request==PICK&&wanted==null)||(request==SAVE&&payload==null)){render();report("Unsupported or interrupted document operation.");return;}
        if(request==PICK){
            candidate=null;AtomicBoolean token=begin(HASH);report("Reading GGUF header and hashing file; this can take time…");
            worker.execute(()->{
                DeviceReadiness.Candidate outcome=null;
                try(InputStream input=getContentResolver().openInputStream(uri)){
                    if(input!=null)outcome=DeviceReadiness.inspect(input,wanted,token::get);
                }catch(Exception ignored){}
                final DeviceReadiness.Candidate inspected=outcome;
                runOnUiThread(()->{if(active()){candidate=token.get()?null:inspected;done(candidate==null?"Candidate check stopped, unsupported or unreadable; no candidate accepted.":candidate.digestMatches?"Candidate digest matched; runtime NOT verified.":"Candidate digest mismatch; do not use this file.");}});
            });
        }else{
            begin(WRITE);report("Writing selected evidence report…");
            worker.execute(()->{
                boolean ok=false;try(OutputStream out=getContentResolver().openOutputStream(uri,"wt")){if(out!=null){out.write(payload);out.flush();ok=true;}}catch(Exception ignored){ok=false;}
                final boolean saved=ok;runOnUiThread(()->{if(active())done(saved?"Device evidence saved. Review before sharing.":"Device evidence save failed; selected output may be incomplete.");});
            });
        }
    }
    @Override public void onBackPressed(){
        if(working==BASELINE||working==HASH){requestStop();return;}
        if(!busy())finish();
    }
    @Override protected void onStop(){if(working==BASELINE||working==HASH)requestStop();super.onStop();}
    @Override protected void onDestroy(){if(stop!=null)stop.set(true);worker.shutdownNow();super.onDestroy();}
}

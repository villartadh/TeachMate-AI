package org.teachmate.offline;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.*;
import java.io.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

/** Explicit local import only. No network access and no teaching data. */
public final class ModelManagerActivity extends Activity {
    private static final int PICK=501;
    private static final ExecutorService WORK=Executors.newSingleThreadExecutor();
    private ModelCandidateStore store;
    private final ModelCandidateStore.Pin[] pins=ModelCandidateStore.catalog();
    private Spinner select;
    private TextView detail,status;
    private Button add,verify,remove,cancel,close;
    private boolean busy,picking;
    private AtomicBoolean stop;
    private ModelCandidateStore.Pin selected;
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        store=new ModelCandidateStore(new File(getNoBackupFilesDir(),"research-models"));
        ScrollView scroll=new ScrollView(this);LinearLayout form=new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);int pad=(int)(20*getResources().getDisplayMetrics().density);
        form.setPadding(pad,pad,pad,pad);scroll.addView(form);setContentView(scroll);
        label(form,"Offline model manager",24);
        label(form,"Research files only. Both listed candidates failed classroom quality gates. Importing a matching file does not enable AI. No automatic download, inference or upload.",16);
        select=new Spinner(this);select.setSaveEnabled(false);String[] names=new String[pins.length];for(int i=0;i<pins.length;i++)names[i]=pins[i].label;
        ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,names);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);select.setAdapter(adapter);form.addView(select);
        detail=label(form,"",15);status=label(form,"Select a model to inspect its pinned checksum.",16);
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        add=button(form,"Import local model file",this::pick);
        verify=button(form,"Verify stored file",()->run("Verifying…",()->store.verify(selected,stop::get)?"Pinned bytes verified. AI remains disabled.":"File absent or checksum mismatch."));
        remove=button(form,"Remove stored file",()->new AlertDialog.Builder(this).setTitle("Remove research model?")
            .setMessage("Only this app-private model copy will be removed. Teaching drafts are unchanged.")
            .setNegativeButton("Cancel",null).setPositiveButton("Remove",(d,w)->run("Removing…",()->{store.remove(selected);return "Model copy removed.";})).show());
        cancel=button(form,"Cancel operation",()->{if(stop!=null)stop.set(true);status.setText("Cancellation requested…");});
        close=button(form,"Return to teaching tools",this::finish);
        select.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
            public void onItemSelected(AdapterView<?> p,View v,int i,long id){render();if(!busy&&!picking)status.setText("Selected research candidate; no AI activation.");}
            public void onNothingSelected(AdapterView<?> p){}
        });
        render();
    }
    private TextView label(LinearLayout f,String s,int size){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);f.addView(t);return t;}
    private Button button(LinearLayout f,String s,Runnable click){Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setOnClickListener(v->click.run());f.addView(b);return b;}
    private void render(){
        ModelCandidateStore.Pin p=pins[Math.max(0,select.getSelectedItemPosition())];
        boolean idle=!busy&&!picking;
        detail.setText(p.label+"\nExpected bytes: "+p.bytes+"\nSHA-256: "+p.digest+(idle?"\n"+(store.present(p)?"Stored copy present; verify before use.":"No stored copy."):""));
        select.setEnabled(idle);add.setEnabled(idle);verify.setEnabled(idle);remove.setEnabled(idle);close.setEnabled(idle);cancel.setEnabled(busy);
    }
    private void pick(){
        if(busy||picking)return;
        selected=pins[select.getSelectedItemPosition()];picking=true;render();
        try{startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_LOCAL_ONLY,true),PICK);}
        catch(RuntimeException e){picking=false;render();status.setText("Local picker unavailable.");}
    }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request!=PICK||!picking)return;picking=false;
        if(result!=RESULT_OK||data==null||data.getData()==null||!"content".equals(data.getData().getScheme())){render();return;}
        final android.net.Uri uri=data.getData();
        run("Importing and checking exact pinned bytes…",()->{
            try(InputStream in=getContentResolver().openInputStream(uri)){
                if(in==null)throw new IOException("File unavailable");
                store.install(selected,in,stop::get);
            }
            return "Verified research file stored privately. AI remains disabled.";
        });
    }
    private interface Job{String execute()throws IOException;}
    private void run(String message,Job job){
        if(busy||picking)return;
        selected=pins[select.getSelectedItemPosition()];busy=true;stop=new AtomicBoolean();render();status.setText(message);
        WORK.execute(()->{
            String result;
            try{result=job.execute();}catch(Exception e){result="Operation stopped or failed; no new model accepted.";}
            final String outcome=result;
            runOnUiThread(()->{if(!isFinishing()&&!isDestroyed()){busy=false;render();status.setText(outcome);}});
        });
    }
    @Override public void onBackPressed(){if(busy){stop.set(true);return;}if(!picking)finish();}
    @Override protected void onStop(){if(busy&&stop!=null)stop.set(true);super.onStop();}
    @Override protected void onDestroy(){if(stop!=null)stop.set(true);super.onDestroy();}
}

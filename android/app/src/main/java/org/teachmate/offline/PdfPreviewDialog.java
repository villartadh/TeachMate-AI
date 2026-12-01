package org.teachmate.offline;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.os.Build;
import android.os.CancellationSignal;
import android.os.OperationCanceledException;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Temporary local preview. Only the reviewed classroom plan is held; no cache files or network. */
final class PdfPreviewDialog {
    interface Actions {
        void save(PdfExport.Pages pages,PdfPaper paper);
        void print(PdfPaper paper);
        void closed();
    }
    private final Activity host;
    private final PdfPlan plan;
    private final Actions actions;
    private final Dialog dialog;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private Spin paperSize,orientation;
    private TextView pageStatus;
    private ImageView imageView;
    private Button previous,next,read,save,print;
    private PdfPaper paper=PdfPaper.letter();
    private PdfExport.Pages pages;
    private Bitmap bitmap;
    private CancellationSignal signal;
    private int page,revision;
    private boolean disposed,initializing=true;
    private static final class Spin { final Spinner view; Spin(Spinner v){view=v;} }
    PdfPreviewDialog(Activity host,PdfPlan plan,String copy,Actions actions){
        this.host=host;this.plan=plan;this.actions=actions;
        dialog=new Dialog(host,android.R.style.Theme_Material_Light_NoActionBar);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout frame=column();frame.setBackgroundColor(Color.rgb(240,245,247));
        frame.setSaveEnabled(false);
        frame.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
        frame.setOnApplyWindowInsetsListener((v,insets)->{
            int l,t,r,b;
            if(Build.VERSION.SDK_INT>=30){android.graphics.Insets safe=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());l=safe.left;t=safe.top;r=safe.right;b=safe.bottom;}
            else{l=insets.getSystemWindowInsetLeft();t=insets.getSystemWindowInsetTop();r=insets.getSystemWindowInsetRight();b=insets.getSystemWindowInsetBottom();}
            v.setPadding(l+dp(12),t+dp(8),r+dp(12),b+dp(8));return insets;
        });
        TextView title=text(frame,copy+" · PDF preview",22);
        if(Build.VERSION.SDK_INT>=28)title.setAccessibilityHeading(true);
        ScrollView scroll=new ScrollView(host);scroll.setFillViewport(false);scroll.setSaveEnabled(false);
        frame.addView(scroll,new LinearLayout.LayoutParams(-1,0,1f));
        LinearLayout body=column();body.setPadding(dp(2),0,dp(2),dp(8));scroll.addView(body);
        text(body,"Choose paper and orientation. The local PDF saves all pages as shown. Android print can change the paper or margins.",14);
        LinearLayout settings=row(body);
        LinearLayout a=column(),b=column();
        settings.addView(a,new LinearLayout.LayoutParams(0,-2,1));
        settings.addView(b,new LinearLayout.LayoutParams(0,-2,1));
        paperSize=spin(a,"Paper size",new String[]{"Letter","A4","Legal"});
        orientation=spin(b,"Orientation",new String[]{"Portrait","Landscape"});
        pageStatus=text(body,"Preparing preview…",16);
        pageStatus.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        LinearLayout nav=row(body);
        previous=button(nav,"Previous page",()->navigate(-1));
        next=button(nav,"Next page",()->navigate(1));
        read=button(body,"Read page text",()->showText());
        imageView=new ImageView(host);imageView.setAdjustViewBounds(true);imageView.setScaleType(ImageView.ScaleType.FIT_CENTER);
        imageView.setBackgroundColor(Color.WHITE);imageView.setContentDescription("PDF preview loading");
        imageView.setSaveEnabled(false);body.addView(imageView,new LinearLayout.LayoutParams(-1,-2));
        LinearLayout footer=row(frame);
        button(footer,"Close",dialog::dismiss);
        save=button(footer,"Save PDF",()->{
            if(pages==null||bitmap==null)return;
            PdfExport.Pages chosen=pages;PdfPaper selected=paper;dialog.dismiss();actions.save(chosen,selected);
        });
        print=button(footer,"Print",()->{
            if(pages==null||bitmap==null)return;
            PdfPaper selected=paper;dialog.dismiss();actions.print(selected);
        });
        AdapterView.OnItemSelectedListener changes=new AdapterView.OnItemSelectedListener(){
            @Override public void onItemSelected(AdapterView<?> parent,View v,int position,long id){
                if(!initializing&&!disposed){
                    PdfPaper selected=choice();
                    if(selected.size!=paper.size||selected.landscape!=paper.landscape){paper=selected;page=0;pages=null;render();}
                }
            }
            @Override public void onNothingSelected(AdapterView<?> parent){}
        };
        paperSize.view.setOnItemSelectedListener(changes);orientation.view.setOnItemSelectedListener(changes);
        dialog.setContentView(frame);dialog.setOnDismissListener(d->dispose());
        controls(false);
        dialog.show();Window window=dialog.getWindow();if(window!=null)window.setLayout(-1,-1);
        frame.requestApplyInsets();initializing=false;render();
    }
    private PdfPaper choice(){return new PdfPaper(PdfPaper.Size.values()[paperSize.view.getSelectedItemPosition()],orientation.view.getSelectedItemPosition()==1);}
    private int dp(int n){return Math.round(n*host.getResources().getDisplayMetrics().density);}
    private LinearLayout column(){LinearLayout l=new LinearLayout(host);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private LinearLayout row(LinearLayout parent){LinearLayout r=new LinearLayout(host);r.setOrientation(LinearLayout.HORIZONTAL);parent.addView(r,new LinearLayout.LayoutParams(-1,-2));return r;}
    private TextView text(LinearLayout parent,String label,int size){TextView t=new TextView(host);t.setText(label);t.setTextSize(size);t.setTextColor(Color.rgb(28,43,54));t.setPadding(0,dp(4),0,dp(4));parent.addView(t,new LinearLayout.LayoutParams(-1,-2));return t;}
    private Spin spin(LinearLayout parent,String label,String[] list){
        TextView t=text(parent,label,14);Spinner v=new Spinner(host);v.setId(View.generateViewId());t.setLabelFor(v.getId());
        ArrayAdapter<String> a=new ArrayAdapter<>(host,android.R.layout.simple_spinner_item,list);a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        v.setAdapter(a);v.setMinimumHeight(dp(48));v.setSaveEnabled(false);parent.addView(v,new LinearLayout.LayoutParams(-1,-2));return new Spin(v);
    }
    private Button button(LinearLayout parent,String label,Runnable action){
        Button b=new Button(host);b.setText(label);b.setAllCaps(false);b.setMinHeight(dp(48));b.setFilterTouchesWhenObscured(true);
        parent.addView(b,parent.getOrientation()==LinearLayout.HORIZONTAL?new LinearLayout.LayoutParams(0,-2,1):new LinearLayout.LayoutParams(-1,-2));
        b.setOnClickListener(v->action.run());return b;
    }
    private void controls(boolean ready){
        previous.setEnabled(ready&&page>0);next.setEnabled(ready&&page+1<pages.count());
        read.setEnabled(ready);save.setEnabled(ready);print.setEnabled(ready);
    }
    private void navigate(int delta){if(pages==null)return;int target=page+delta;if(target>=0&&target<pages.count()){page=target;render();}}
    private void clearImage(){imageView.setImageDrawable(null);if(bitmap!=null){bitmap.recycle();bitmap=null;}}
    private void render(){
        if(signal!=null)signal.cancel();
        signal=new CancellationSignal();final CancellationSignal cancel=signal;final int token=++revision;
        final PdfPaper selected=paper;final int target=page;final PdfExport.Pages cached=pages;
        clearImage();controls(false);pageStatus.setText("Preparing "+selected.label()+"…");imageView.setContentDescription("PDF preview loading");
        worker.execute(()->{
            try{
                PdfExport.Pages layout=cached==null?PdfExport.layout(plan,PdfExport.Spec.paper(selected),cancel):cached;
                Bitmap rendered=PdfExport.preview(layout,target,cancel);
                host.runOnUiThread(()->{
                    if(disposed||token!=revision||cancel.isCanceled()||host.isDestroyed()){rendered.recycle();return;}
                    pages=layout;bitmap=rendered;imageView.setImageBitmap(bitmap);
                    pageStatus.setText("Preview page "+(target+1)+" of "+layout.count()+" · "+selected.label());
                    imageView.setContentDescription("Rendered PDF page "+(target+1)+" of "+layout.count()+". Use Read page text for its text alternative.");
                    controls(true);
                });
            }catch(OperationCanceledException ignored){}
            catch(RuntimeException failure){host.runOnUiThread(()->{
                if(!disposed&&token==revision){pages=null;pageStatus.setText("Preview could not be rendered. Choose another paper size, or close and edit the draft.");controls(false);}
            });}
        });
    }
    private void showText(){
        if(pages==null||bitmap==null)return;
        TextView content=new TextView(host);content.setText(PdfExport.pageText(pages,page));content.setTextSize(16);
        content.setTextIsSelectable(true);content.setPadding(dp(16),dp(8),dp(16),dp(8));
        ScrollView scroll=new ScrollView(host);scroll.addView(content);
        new AlertDialog.Builder(host).setTitle("Page text · "+(page+1)+" of "+pages.count()).setView(scroll).setPositiveButton("Close text",null).show();
    }
    void close(){if(!disposed)dialog.dismiss();}
    private void dispose(){if(disposed)return;disposed=true;++revision;if(signal!=null)signal.cancel();worker.shutdownNow();clearImage();actions.closed();}
}

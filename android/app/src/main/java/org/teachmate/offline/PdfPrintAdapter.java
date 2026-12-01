package org.teachmate.offline;

import android.os.Bundle;
import android.os.CancellationSignal;
import android.os.OperationCanceledException;
import android.os.ParcelFileDescriptor;
import android.print.PageRange;
import android.print.PrintAttributes;
import android.print.PrintDocumentAdapter;
import android.print.PrintDocumentInfo;
import java.io.OutputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** The Android print framework sees only the selected reviewed copy. */
final class PdfPrintAdapter extends PrintDocumentAdapter {
    private final PdfPlan plan;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private PdfExport.Pages pages;
    PdfPrintAdapter(PdfPlan plan){this.plan=plan;}
    @Override public void onLayout(PrintAttributes oldAttrs,PrintAttributes attrs,CancellationSignal cancel,
                                   LayoutResultCallback callback,Bundle extras){
        worker.execute(()->{
            try{
                pages=null;
                PdfExport.Pages next=PdfExport.layout(plan,PdfExport.Spec.print(attrs),cancel);
                cancel.throwIfCanceled();pages=next;
                callback.onLayoutFinished(new PrintDocumentInfo.Builder(plan.filename)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT).setPageCount(next.count()).build(),!attrs.equals(oldAttrs));
            }catch(OperationCanceledException e){callback.onLayoutCancelled();}
            catch(RuntimeException e){callback.onLayoutFailed("Unable to fit reviewed copy on selected paper.");}
        });
    }
    @Override public void onWrite(PageRange[] ranges,ParcelFileDescriptor destination,CancellationSignal cancel,
                                  WriteResultCallback callback){
        worker.execute(()->{
            PageRange[] actual;
            try(OutputStream out=new ParcelFileDescriptor.AutoCloseOutputStream(destination)){
                cancel.throwIfCanceled();
                if(pages==null)throw new IllegalStateException("Layout required");
                actual=PdfExport.write(pages,ranges,out,cancel);
            }catch(OperationCanceledException e){callback.onWriteCancelled();return;}
            catch(Exception e){callback.onWriteFailed("Unable to render selected reviewed pages.");return;}
            if(cancel.isCanceled())callback.onWriteCancelled();else callback.onWriteFinished(actual);
        });
    }
    @Override public void onFinish(){worker.shutdown();}
}

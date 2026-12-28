package cn.qinghe.ledger;

import android.content.*;
import android.graphics.*;
import android.net.Uri;
import org.json.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.*;
import static cn.qinghe.ledger.Ledger.*;

/** The ViewModel calls these methods on the same worker as SQLite and desktop reads. */
final class Transfers {
    private final Context app;
    private final Ledger book;
    private final Ledger.Database db;
    final File pictures, snapshot;
    Transfers(Context app, Ledger book) {
        this.app=app;
        this.book=book;
        db=book.db;
        pictures=new File(app.getFilesDir(),"photos");
        snapshot=new File(app.getCacheDir(),"restore.tmp");
    }
    private File getCacheDir(){return app.getCacheDir();}
    private ContentResolver getContentResolver(){return app.getContentResolver();}
    void cleanup(String restored){
        pictures.mkdirs();
        File[] files=getCacheDir().listFiles();
        if(files!=null)for(File f:files)if((f.getName().startsWith("Qinghe-")||
            f.getName().startsWith("capture-")||f.equals(snapshot))&&
            f.lastModified()<System.currentTimeMillis()-86400000L)f.delete();
        cleanupPictures(restored);
    }
    Uri share() throws Exception {
        File f=File.createTempFile("Qinghe-"+LocalDate.now()+"-",".csv",getCacheDir());
        try(OutputStream out=new FileOutputStream(f)){writeBackup(out);}
        return ExchangeProvider.uri(app,f);
    }
    JSONObject export(Uri uri,boolean full)throws Exception{
        validateUri(uri);
        JSONObject report;
        try(OutputStream out=getContentResolver().openOutputStream(uri,"wt")){
            if(out==null)throw new IOException();
            report=full?archive().write(out):obj("count",writeBackup(out),"full",false);
        }
        db.execute("INSERT INTO exports VALUES(?,?,?,?)",id(),System.currentTimeMillis(),uri.toString(),full?1:0);
        return report;
    }
    JSONObject preview(Uri uri)throws Exception{
        validateUri(uri);
        try{
            try(InputStream in=getContentResolver().openInputStream(uri);OutputStream out=new FileOutputStream(snapshot)){
                if(in==null)throw new IOException();
                byte[] buf=new byte[16384];int n;
                while((n=in.read(buf))!=-1)out.write(buf,0,n);
            }
            return readBackup(false).put("name",displayName(uri));
        }catch(Exception e){snapshot.delete();throw e;}
    }
    JSONObject restore()throws Exception{
        try{return readBackup(true);}finally{snapshot.delete();}
    }
    String capture(File f)throws Exception{
        try{return addPhoto(ImageDecoder.createSource(f));}finally{f.delete();}
    }
    private void cleanupPictures(String restored){
        try{
            File[] files=pictures.listFiles();
            if(files==null||files.length==0)return;
            Set<String> used=new HashSet<>();
            JSONArray rows=db.query("SELECT photos FROM bills WHERE photos<>'[]'");
            for(int i=0;i<rows.length();i++){
                JSONArray photos=new JSONArray(rows.getJSONObject(i).getString("photos"));
                for(int j=0;j<photos.length();j++)used.add(photos.getString(j));
            }
            for(File f:files){
                String name=f.getName().replace("thumb-","");
                if(!used.contains(name)&&!restored.contains(name)&&f.lastModified()<System.currentTimeMillis()-86400000L) f.delete();
            }
        }catch(Exception ignored){}
    }
    private void validateUri(Uri u){
        require(u!=null&&"content".equals(u.getScheme())&&!(app.getPackageName()+".exchange").equals(u.getAuthority()),"请选择有效文件");
    }
    String selectedPhoto(Uri uri) throws Exception{
        validateUri(uri);
        return addPhoto(ImageDecoder.createSource(getContentResolver(),uri));
    }
    private String addPhoto(ImageDecoder.Source source) throws Exception{
        Bitmap image=ImageDecoder.decodeBitmap(source,(decoder,info,src)->{
            int w=info.getSize().getWidth(),h=info.getSize().getHeight();
            float scale=Math.min(1f,2048f/Math.max(w,h));
            decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
            decoder.setTargetSize(Math.max(1,Math.round(w*scale)),Math.max(1,Math.round(h*scale)));
        });
        String name=id()+".jpg";
        try{
            saveBitmap(image,name,91);
            Bitmap thumb=android.media.ThumbnailUtils.extractThumbnail(image,168,168);
            saveBitmap(thumb,"thumb-"+name,82);
            if(thumb!=image)thumb.recycle();
        }finally{image.recycle();}
        return name;
    }
    private void saveBitmap(Bitmap b,String name,int quality) throws IOException {
        try(OutputStream out=new FileOutputStream(new File(pictures,name))){
            if(!b.compress(Bitmap.CompressFormat.JPEG,quality,out))throw new IOException();
        }
    }
    private int writeBackup(OutputStream out) throws Exception {
        if(out==null)throw new IOException();
        return new Backup(book).write(new BufferedWriter(new OutputStreamWriter(out,StandardCharsets.UTF_8)));
    }
    private String displayName(Uri uri){
        String name=android.provider.OpenableColumns.DISPLAY_NAME;
        try(android.database.Cursor c=getContentResolver().query(uri,new String[]{name},null,null,null)){
            if(c!=null&&c.moveToFirst()&&!c.isNull(0))return c.getString(0);
        }catch(RuntimeException ignored){}
        return "所选文件";
    }
    private Archive archive(){
        return new Archive(book,pictures,(photo,thumb)->{
            BitmapFactory.Options options=new BitmapFactory.Options();
            options.inJustDecodeBounds=true;
            BitmapFactory.decodeFile(photo.getPath(),options);
            require("image/jpeg".equals(options.outMimeType)&&options.outWidth>0&&options.outHeight>0&&
                Math.max(options.outWidth,options.outHeight)<=2048,"图片格式或尺寸异常");
            Bitmap image=BitmapFactory.decodeFile(photo.getPath());
            require(image!=null,"图片解码失败");
            try{
                Bitmap mini=android.media.ThumbnailUtils.extractThumbnail(image,168,168);
                try{saveBitmap(mini,thumb.getName(),82);}
                finally{if(mini!=image)mini.recycle();}
            }finally{image.recycle();}
        });
    }
    private JSONObject readBackup(boolean commit) throws Exception{
        return archive().read(snapshot,commit);
    }
}

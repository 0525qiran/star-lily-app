package com.starlily.app;

import android.content.ClipData;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Intent;
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Base64;

import androidx.core.content.FileProvider;

import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;

/**
 * 相册原生桥：保存图片到系统相册（Pictures/YL）、调起系统分享面板（微信 / QQ 等）。
 * 只被 album.html 调用；网页端没有这个插件时走浏览器下载 / Web Share 兜底。
 */
@CapacitorPlugin(name = "AlbumNative")
public class AlbumNativePlugin extends Plugin {

    private static String extOf(String name) {
        String n = name == null ? "" : name.toLowerCase();
        if (n.endsWith(".png")) return "png";
        if (n.endsWith(".webp")) return "webp";
        return "jpg";
    }

    private static String mimeOf(String name) {
        String e = extOf(name);
        if (e.equals("png")) return "image/png";
        if (e.equals("webp")) return "image/webp";
        return "image/jpeg";
    }

    private byte[] decodeBase64(String data) {
        if (data == null) return null;
        String d = data;
        int comma = d.indexOf(',');
        if (d.startsWith("data:") && comma > 0) d = d.substring(comma + 1);
        return Base64.decode(d, Base64.DEFAULT);
    }

    @PluginMethod
    public void saveToGallery(PluginCall call) {
        String data = call.getString("base64");
        String name = call.getString("name", "YL_photo.jpg");
        if (data == null) { call.reject("缺少图片数据"); return; }
        try {
            byte[] bytes = decodeBase64(data);
            String mime = mimeOf(name);
            if (Build.VERSION.SDK_INT >= 29) {
                ContentResolver resolver = getContext().getContentResolver();
                ContentValues values = new ContentValues();
                values.put(MediaStore.Images.Media.DISPLAY_NAME, name);
                values.put(MediaStore.Images.Media.MIME_TYPE, mime);
                values.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/YL");
                values.put(MediaStore.Images.Media.IS_PENDING, 1);
                Uri uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
                if (uri == null) { call.reject("无法写入系统相册"); return; }
                try (OutputStream out = resolver.openOutputStream(uri)) {
                    out.write(bytes);
                }
                values.clear();
                values.put(MediaStore.Images.Media.IS_PENDING, 0);
                resolver.update(uri, values, null, null);
            } else {
                File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "YL");
                if (!dir.exists() && !dir.mkdirs()) { call.reject("无法创建相册目录"); return; }
                File f = new File(dir, name);
                try (FileOutputStream out = new FileOutputStream(f)) { out.write(bytes); }
                MediaScannerConnection.scanFile(getContext(), new String[]{ f.getAbsolutePath() }, new String[]{ mime }, null);
            }
            JSObject ret = new JSObject();
            ret.put("saved", true);
            call.resolve(ret);
        } catch (Exception e) {
            call.reject("保存失败: " + e.getMessage());
        }
    }

    @PluginMethod
    public void shareImage(PluginCall call) {
        String data = call.getString("base64");
        String name = call.getString("name", "YL_photo.jpg");
        String text = call.getString("text", "");
        if (data == null) { call.reject("缺少图片数据"); return; }
        try {
            byte[] bytes = decodeBase64(data);
            File dir = new File(getContext().getCacheDir(), "share");
            if (!dir.exists()) dir.mkdirs();
            File f = new File(dir, name);
            try (FileOutputStream out = new FileOutputStream(f)) { out.write(bytes); }
            Uri uri = FileProvider.getUriForFile(getContext(), getContext().getPackageName() + ".fileprovider", f);
            Intent send = new Intent(Intent.ACTION_SEND);
            send.setType(mimeOf(name));
            send.putExtra(Intent.EXTRA_STREAM, uri);
            if (text != null && !text.isEmpty()) send.putExtra(Intent.EXTRA_TEXT, text);
            send.setClipData(ClipData.newRawUri("", uri));
            send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            Intent chooser = Intent.createChooser(send, "分享到");
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            getActivity().startActivity(chooser);
            JSObject ret = new JSObject();
            ret.put("shared", true);
            call.resolve(ret);
        } catch (Exception e) {
            call.reject("分享失败: " + e.getMessage());
        }
    }

    /** 横屏确认：只有用户点了「横屏查看」才允许横屏；竖屏时锁回竖屏。 */
    @PluginMethod
    public void setOrientation(PluginCall call) {
        final String mode = call.getString("mode", "portrait");
        try {
            final android.app.Activity act = getActivity();
            if (act == null) { call.reject("no activity"); return; }
            act.runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    try {
                        if ("landscape".equals(mode)) {
                            act.setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
                        } else {
                            act.setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
                        }
                    } catch (Exception ignored) { }
                }
            });
            JSObject ret = new JSObject();
            ret.put("mode", mode);
            call.resolve(ret);
        } catch (Exception e) {
            call.reject("切换方向失败: " + e.getMessage());
        }
    }

    @PluginMethod
    public void shareText(PluginCall call) {
        String text = call.getString("text", "");
        try {
            Intent send = new Intent(Intent.ACTION_SEND);
            send.setType("text/plain");
            send.putExtra(Intent.EXTRA_TEXT, text);
            Intent chooser = Intent.createChooser(send, "分享到");
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            getActivity().startActivity(chooser);
            JSObject ret = new JSObject();
            ret.put("shared", true);
            call.resolve(ret);
        } catch (Exception e) {
            call.reject("分享失败: " + e.getMessage());
        }
    }
}

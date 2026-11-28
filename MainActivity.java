package com.trimui.led;

import android.app.Activity;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import java.io.DataOutputStream;

public class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WebView wv = new WebView(this);
        WebSettings ws = wv.getSettings();
        ws.setJavaScriptEnabled(true);
        wv.addJavascriptInterface(new LedBridge(), "Android");
        setContentView(wv);

        String html = "<!DOCTYPE html><html><head><meta charset='utf-8'>" +
            "<style>" +
            "body{background:#121212;color:#fff;font-family:sans-serif;text-align:center;margin:0;padding:14px;}" +
            ".row{display:flex;flex-wrap:wrap;justify-content:center;gap:10px;margin-bottom:18px;}" +
            "button{background:#2a2a2a;color:#fff;border:2px solid #555;border-radius:12px;padding:12px 15px;font-size:15px;font-weight:bold;}" +
            "button:focus,button:active{border-color:#fff;background:#444;}" +
            ".dot{width:54px;height:54px;border-radius:50%;border:3px solid #fff;padding:0;}" +
            "</style></head><body>" +
            "<div class='row'>" +
            "<button onclick=\"m(2)\">Радуга</button>" +
            "<button onclick=\"m(1)\">Дыхание</button>" +
            "<button onclick=\"m(3)\">Вращение</button>" +
            "<button onclick=\"m(4)\">Мигание</button>" +
            "<button style='background:#611;border-color:#f44' onclick=\"off()\">Выкл</button>" +
            "</div>" +
            "<div class='row'>" +
            "<button class='dot' style='background:#FF0000' onclick=\"c('FF0000')\"></button>" +
            "<button class='dot' style='background:#FF6600' onclick=\"c('FF6600')\"></button>" +
            "<button class='dot' style='background:#FFFF00' onclick=\"c('FFFF00')\"></button>" +
            "<button class='dot' style='background:#00FF00' onclick=\"c('00FF00')\"></button>" +
            "<button class='dot' style='background:#00FFFF' onclick=\"c('00FFFF')\"></button>" +
            "<button class='dot' style='background:#0000FF' onclick=\"c('0000FF')\"></button>" +
            "<button class='dot' style='background:#8000FF' onclick=\"c('8000FF')\"></button>" +
            "<button class='dot' style='background:#FF0080' onclick=\"c('FF0080')\"></button>" +
            "<button class='dot' style='background:#FFFFFF' onclick=\"c('FFFFFF')\"></button>" +
            "</div>" +
            "<div class='row'>" +
            "<button onclick=\"b(60)\">25%</button>" +
            "<button onclick=\"b(130)\">50%</button>" +
            "<button onclick=\"b(200)\">80%</button>" +
            "<button onclick=\"b(255)\">100%</button>" +
            "</div>" +
            "<script>" +
            "var curB=200,curM=0,curC='8000FF';" +
            "function go(){Android.setLed(curB,curM,curC);}" +
            "function m(x){curM=x;if(curB==0)curB=200;go();}" +
            "function c(x){curC=x;if(curM==2||curM==3)curM=0;if(curB==0)curB=200;go();}" +
            "function b(x){curB=x;go();}" +
            "function off(){Android.setLed(0,0,'000000');}" +
            "</script></body></html>";

        wv.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null);
    }

    public static class LedBridge {
        @JavascriptInterface
        public void setLed(int b, int m, String c) {
            try {
                Process p = Runtime.getRuntime().exec("su");
                DataOutputStream os = new DataOutputStream(p.getOutputStream());
                String cmd =
                    "echo 1 > /sys/class/led_anim/enable 2>/dev/null; " +
                    "echo 1 > /sys/devices/platform/led_anim/enable 2>/dev/null; " +
                    "echo " + b + " > /sys/class/led_anim/max_scale 2>/dev/null; " +
                    "echo " + b + " > /sys/class/led_anim/brightness 2>/dev/null; " +
                    "echo " + b + " > /sys/class/leds/led_l/brightness 2>/dev/null; " +
                    "echo " + b + " > /sys/class/leds/led_r/brightness 2>/dev/null; " +
                    "echo " + m + " > /sys/class/led_anim/effect_lr 2>/dev/null; " +
                    "echo " + m + " > /sys/class/led_anim/effect_l 2>/dev/null; " +
                    "echo " + m + " > /sys/class/led_anim/effect_r 2>/dev/null; " +
                    "echo " + c + " > /sys/class/led_anim/effect_rgb_hex_lr 2>/dev/null; " +
                    "echo " + c + " > /sys/class/led_anim/effect_rgb_hex_l 2>/dev/null; " +
                    "echo " + c + " > /sys/class/led_anim/effect_rgb_hex_r 2>/dev/null; " +
                    "echo 1 > /sys/class/led_anim/effect_enable 2>/dev/null\n";
                os.writeBytes(cmd);
                os.writeBytes("exit\n");
                os.flush();
                p.waitFor();
            } catch (Exception ignored) {}
        }
    }
}

package com.trimui.led;

import android.app.Activity;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import java.io.DataOutputStream;

public class MainActivity extends Activity {
    private static Process animProc = null;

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
            "<button class='dot' style='background:#FF0000' onclick=\"c(10,0,0)\"></button>" +
            "<button class='dot' style='background:#FF6600' onclick=\"c(10,4,0)\"></button>" +
            "<button class='dot' style='background:#FFFF00' onclick=\"c(10,10,0)\"></button>" +
            "<button class='dot' style='background:#00FF00' onclick=\"c(0,10,0)\"></button>" +
            "<button class='dot' style='background:#00FFFF' onclick=\"c(0,10,10)\"></button>" +
            "<button class='dot' style='background:#0000FF' onclick=\"c(0,0,10)\"></button>" +
            "<button class='dot' style='background:#8000FF' onclick=\"c(6,0,10)\"></button>" +
            "<button class='dot' style='background:#FF0080' onclick=\"c(10,0,5)\"></button>" +
            "<button class='dot' style='background:#FFFFFF' onclick=\"c(10,10,10)\"></button>" +
            "</div>" +
            "<div class='row'>" +
            "<button onclick=\"b(2)\">25%</button>" +
            "<button onclick=\"b(5)\">50%</button>" +
            "<button onclick=\"b(8)\">80%</button>" +
            "<button onclick=\"b(10)\">100%</button>" +
            "</div>" +
            "<script>" +
            "var curB=8,curM=0,cr=6,cg=0,cb=10;" +
            "function go(){Android.setLed(curB,curM,cr,cg,cb);}" +
            "function m(x){curM=x;if(curB==0)curB=8;go();}" +
            "function c(r,g,bl){cr=r;cg=g;cb=bl;if(curM==2||curM==3)curM=0;if(curB==0)curB=8;go();}" +
            "function b(x){curB=x;go();}" +
            "function off(){Android.setLed(0,0,0,0,0);}" +
            "</script></body></html>";

        wv.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null);
    }

    public static class LedBridge {
        @JavascriptInterface
        public void setLed(int br, int mode, int r, int g, int b) {
            new Thread(() -> {
                try {
                    if (animProc != null) {
                        animProc.destroy();
                        animProc = null;
                    }
                    Runtime.getRuntime().exec(new String[]{"su", "-c", "pkill -f trimui_led_loop"}).waitFor();

                    int rr = (r * br) / 10;
                    int gg = (g * br) / 10;
                    int bb = (b * br) / 10;

                    StringBuilder sb = new StringBuilder();
                    sb.append("set_rgb(){ echo $3 > /sys/class/leds/sunxi_led${1}r/brightness 2>/dev/null; ");
                    sb.append("echo $2 > /sys/class/leds/sunxi_led${1}g/brightness 2>/dev/null; ");
                    sb.append("echo $4 > /sys/class/leds/sunxi_led${1}b/brightness 2>/dev/null; };\n");

                    if (br == 0) {
                        sb.append("for i in $(seq 1 22); do set_rgb $i 0 0 0; done\n");
                    } else if (mode == 0) {
                        sb.append("for i in $(seq 1 22); do set_rgb $i ").append(rr).append(" ").append(gg).append(" ").append(bb).append("; done\n");
                    } else if (mode == 2) {
                        sb.append("cols='10:0:0 10:4:0 10:10:0 0:10:0 0:10:10 0:0:10 6:0:10'; ");
                        sb.append("idx=0; for i in $(seq 1 22); do ");
                        sb.append("c=$(echo $cols | cut -d' ' -f$(( (idx % 7) + 1 ))); ");
                        sb.append("r1=$(( $(echo $c | cut -d: -f1) * ").append(br).append(" / 10 )); ");
                        sb.append("g1=$(( $(echo $c | cut -d: -f2) * ").append(br).append(" / 10 )); ");
                        sb.append("b1=$(( $(echo $c | cut -d: -f3) * ").append(br).append(" / 10 )); ");
                        sb.append("set_rgb $i $r1 $g1 $b1; idx=$((idx+1)); done\n");
                    } else if (mode == 3) {
                        sb.append("sh -c 'exec -a trimui_led_loop sh -c \"");
                        sb.append("set_rgb(){ echo \\$3 > /sys/class/leds/sunxi_led\\${1}r/brightness 2>/dev/null; echo \\$2 > /sys/class/leds/sunxi_led\\${1}g/brightness 2>/dev/null; echo \\$4 > /sys/class/leds/sunxi_led\\${1}b/brightness 2>/dev/null; }; ");
                        sb.append("cols=\\\"10:0:0 10:4:0 10:10:0 0:10:0 0:10:10 0:0:10 6:0:10\\\"; off=0; ");
                        sb.append("while true; do for i in \\$(seq 1 11); do ");
                        sb.append("c=\\$(echo \\$cols | cut -d\\\" \\\" -f\\$(( ((i+off) % 7) + 1 ))); ");
                        sb.append("r1=\\$(( \\$(echo \\$c | cut -d: -f1) * ").append(br).append(" / 10 )); ");
                        sb.append("g1=\\$(( \\$(echo \\$c | cut -d: -f2) * ").append(br).append(" / 10 )); ");
                        sb.append("b1=\\$(( \\$(echo \\$c | cut -d: -f3) * ").append(br).append(" / 10 )); ");
                        sb.append("set_rgb \\$i \\$r1 \\$g1 \\$b1; set_rgb \\$((i+11)) \\$r1 \\$g1 \\$b1; done; ");
                        sb.append("off=\\$((off+1)); sleep 0.12; done\"' &\n");
                    } else if (mode == 1) {
                        sb.append("sh -c 'exec -a trimui_led_loop sh -c \"");
                        sb.append("set_rgb(){ echo \\$3 > /sys/class/leds/sunxi_led\\${1}r/brightness 2>/dev/null; echo \\$2 > /sys/class/leds/sunxi_led\\${1}g/brightness 2>/dev/null; echo \\$4 > /sys/class/leds/sunxi_led\\${1}b/brightness 2>/dev/null; }; ");
                        sb.append("while true; do for s in 1 2 4 6 8 10 8 6 4 2 1; do ");
                        sb.append("r1=\\$(( ").append(rr).append(" * s / 10 )); g1=\\$(( ").append(gg).append(" * s / 10 )); b1=\\$(( ").append(bb).append(" * s / 10 )); ");
                        sb.append("for i in \\$(seq 1 22); do set_rgb \\$i \\$r1 \\$g1 \\$b1; done; sleep 0.08; done; done\"' &\n");
                    } else if (mode == 4) {
                        sb.append("sh -c 'exec -a trimui_led_loop sh -c \"");
                        sb.append("set_rgb(){ echo \\$3 > /sys/class/leds/sunxi_led\\${1}r/brightness 2>/dev/null; echo \\$2 > /sys/class/leds/sunxi_led\\${1}g/brightness 2>/dev/null; echo \\$4 > /sys/class/leds/sunxi_led\\${1}b/brightness 2>/dev/null; }; ");
                        sb.append("while true; do for i in \\$(seq 1 22); do set_rgb \\$i ").append(rr).append(" ").append(gg).append(" ").append(bb).append("; done; sleep 0.35; ");
                        sb.append("for i in \\$(seq 1 22); do set_rgb \\$i 0 0 0; done; sleep 0.35; done\"' &\n");
                    }

                    Process p = Runtime.getRuntime().exec("su");
                    DataOutputStream os = new DataOutputStream(p.getOutputStream());
                    os.writeBytes(sb.toString());
                    os.writeBytes("exit\n");
                    os.flush();
                    p.waitFor();
                } catch (Exception ignored) {}
            }).start();
        }
    }
}

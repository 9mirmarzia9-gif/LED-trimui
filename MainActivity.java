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
            "body{background:#121212;color:#fff;font-family:sans-serif;text-align:center;margin:0;padding:10px;}" +
            ".row{display:flex;flex-wrap:wrap;justify-content:center;gap:8px;margin-bottom:12px;}" +
            "button{background:#262626;color:#fff;border:2px solid #444;border-radius:10px;padding:10px 13px;font-size:14px;font-weight:bold;}" +
            "button.sel{border-color:#00e5ff;background:#163840;}" +
            "button:focus,button:active{border-color:#fff;}" +
            ".dot{width:48px;height:48px;border-radius:50%;border:3px solid #fff;padding:0;}" +
            "</style></head><body>" +
            "<div class='row'>" +
            "<button id='t0' class='sel' onclick='tgt(0)'>Оба стика</button>" +
            "<button id='t1' onclick='tgt(1)'>Левый стик</button>" +
            "<button id='t2' onclick='tgt(2)'>Правый стик</button>" +
            "</div>" +
            "<div class='row'>" +
            "<button onclick='m(2)'>Радуга</button>" +
            "<button onclick='m(1)'>Дыхание</button>" +
            "<button onclick='m(3)'>Вращение</button>" +
            "<button onclick='m(4)'>Мигание</button>" +
            "<button style='background:#611;border-color:#f44' onclick='off()'>Выкл</button>" +
            "</div>" +
            "<div class='row'>" +
            "<button class='dot' style='background:#FF0000' onclick='c(10,0,0)'></button>" +
            "<button class='dot' style='background:#FF6600' onclick='c(10,4,0)'></button>" +
            "<button class='dot' style='background:#FFFF00' onclick='c(10,10,0)'></button>" +
            "<button class='dot' style='background:#00FF00' onclick='c(0,10,0)'></button>" +
            "<button class='dot' style='background:#00FFFF' onclick='c(0,10,10)'></button>" +
            "<button class='dot' style='background:#0000FF' onclick='c(0,0,10)'></button>" +
            "<button class='dot' style='background:#8000FF' onclick='c(6,0,10)'></button>" +
            "<button class='dot' style='background:#FF0080' onclick='c(10,0,5)'></button>" +
            "<button class='dot' style='background:#FFFFFF' onclick='c(10,10,10)'></button>" +
            "</div>" +
            "<div class='row'>" +
            "<button onclick='b(2)'>25%</button>" +
            "<button onclick='b(5)'>50%</button>" +
            "<button onclick='b(8)'>80%</button>" +
            "<button onclick='b(10)'>100%</button>" +
            "</div>" +
            "<script>" +
            "var curT=0;" +
            "var st=[{b:8,m:0,r:6,g:0,bl:10},{b:8,m:0,r:6,g:0,bl:10},{b:8,m:0,r:6,g:0,bl:10}];" +
            "function tgt(t){curT=t;for(var i=0;i<3;i++)document.getElementById('t'+i).className=(i==t?'sel':'');}" +
            "function apply(idx){var s=st[idx];Android.setLed(idx,s.b,s.m,s.r,s.g,s.bl);}" +
            "function upd(fn){if(curT==0){fn(st[1]);fn(st[2]);apply(1);setTimeout(function(){apply(2);},70);}else{fn(st[curT]);apply(curT);}}" +
            "function m(x){upd(function(s){s.m=x;if(s.b==0)s.b=8;});}" +
            "function c(r,g,bl){upd(function(s){s.r=r;s.g=g;s.bl=bl;if(s.m==2||s.m==3)s.m=0;if(s.b==0)s.b=8;});}" +
            "function b(x){upd(function(s){s.b=x;});}" +
            "function off(){upd(function(s){s.b=0;s.m=0;});}" +
            "</script></body></html>";

        wv.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null);
    }

    public static class LedBridge {
        @JavascriptInterface
        public synchronized void setLed(int side, int br, int mode, int r, int g, int b) {
            new Thread(() -> {
                try {
                    String tag = (side == 1) ? "L" : "R";
                    String range = (side == 1) ? "1 2 3 4 5 6 7 8 9 10 11" : "12 13 14 15 16 17 18 19 20 21 22";
                    String scriptPath = "/data/adb/trimui_led_" + tag + ".sh";

                    int rr = (r * br) / 10;
                    int gg = (g * br) / 10;
                    int bb = (b * br) / 10;

                    StringBuilder sc = new StringBuilder();
                    sc.append("#!/system/bin/sh\n");
                    sc.append("set_rgb(){\n");
                    sc.append("  echo $3 > /sys/class/leds/sunxi_led${1}r/brightness 2>/dev/null\n");
                    sc.append("  echo $2 > /sys/class/leds/sunxi_led${1}g/brightness 2>/dev/null\n");
                    sc.append("  echo $4 > /sys/class/leds/sunxi_led${1}b/brightness 2>/dev/null\n");
                    sc.append("}\n");

                    if (br == 0) {
                        sc.append("for i in ").append(range).append("; do set_rgb $i 0 0 0; done\n");
                    } else if (mode == 0) {
                        sc.append("for i in ").append(range).append("; do set_rgb $i ").append(rr).append(" ").append(gg).append(" ").append(bb).append("; done\n");
                    } else if (mode == 2) {
                        sc.append("cols='10:0:0 10:4:0 10:10:0 0:10:0 0:10:10 0:0:10 6:0:10'\n");
                        sc.append("idx=0; for i in ").append(range).append("; do\n");
                        sc.append("  c=$(echo $cols | cut -d' ' -f$(( (idx % 7) + 1 )))\n");
                        sc.append("  r1=$(( $(echo $c | cut -d: -f1) * ").append(br).append(" / 10 ))\n");
                        sc.append("  g1=$(( $(echo $c | cut -d: -f2) * ").append(br).append(" / 10 ))\n");
                        sc.append("  b1=$(( $(echo $c | cut -d: -f3) * ").append(br).append(" / 10 ))\n");
                        sc.append("  set_rgb $i $r1 $g1 $b1; idx=$((idx+1))\n");
                        sc.append("done\n");
                    } else if (mode == 3) {
                        sc.append("cols='10:0:0 10:4:0 10:10:0 0:10:0 0:10:10 0:0:10 6:0:10'; off=0\n");
                        sc.append("while true; do\n");
                        sc.append("  idx=0; for i in ").append(range).append("; do\n");
                        sc.append("    c=$(echo $cols | cut -d' ' -f$(( ((idx+off) % 7) + 1 )))\n");
                        sc.append("    r1=$(( $(echo $c | cut -d: -f1) * ").append(br).append(" / 10 ))\n");
                        sc.append("    g1=$(( $(echo $c | cut -d: -f2) * ").append(br).append(" / 10 ))\n");
                        sc.append("    b1=$(( $(echo $c | cut -d: -f3) * ").append(br).append(" / 10 ))\n");
                        sc.append("    set_rgb $i $r1 $g1 $b1; idx=$((idx+1))\n");
                        sc.append("  done\n");
                        sc.append("  off=$((off+1)); sleep 0.16\n");
                        sc.append("done\n");
                    } else if (mode == 1) {
                        sc.append("while true; do\n");
                        sc.append("  for s in 1 2 4 6 8 10 8 6 4 2 1; do\n");
                        sc.append("    r1=$(( ").append(rr).append(" * s / 10 )); g1=$(( ").append(gg).append(" * s / 10 )); b1=$(( ").append(bb).append(" * s / 10 ))\n");
                        sc.append("    for i in ").append(range).append("; do set_rgb $i $r1 $g1 $b1; done\n");
                        sc.append("    sleep 0.1\n");
                        sc.append("  done\n");
                        sc.append("done\n");
                    } else if (mode == 4) {
                        sc.append("while true; do\n");
                        sc.append("  for i in ").append(range).append("; do set_rgb $i ").append(rr).append(" ").append(gg).append(" ").append(bb).append("; done\n");
                        sc.append("  sleep 0.45\n");
                        sc.append("  for i in ").append(range).append("; do set_rgb $i 0 0 0; done\n");
                        sc.append("  sleep 0.45\n");
                        sc.append("done\n");
                    }

                    String monitorScript =
                        "#!/system/bin/sh\n" +
                        "sleep 6\n" +
                        "CHG_MODE=0\n" +
                        "LAST_STATE=\"\"\n" +
                        "set_all() {\n" +
                        "  for i in $(seq 1 22); do\n" +
                        "    echo $2 > /sys/class/leds/sunxi_led${i}r/brightness 2>/dev/null\n" +
                        "    echo $1 > /sys/class/leds/sunxi_led${i}g/brightness 2>/dev/null\n" +
                        "    echo $3 > /sys/class/leds/sunxi_led${i}b/brightness 2>/dev/null\n" +
                        "  done\n" +
                        "}\n" +
                        "start_user_leds() {\n" +
                        "  pkill -9 -f 'trimui_led_L.sh' 2>/dev/null\n" +
                        "  pkill -9 -f 'trimui_led_R.sh' 2>/dev/null\n" +
                        "  [ -f /data/adb/trimui_led_L.sh ] && nohup sh /data/adb/trimui_led_L.sh >/dev/null 2>&1 &\n" +
                        "  [ -f /data/adb/trimui_led_R.sh ] && nohup sh /data/adb/trimui_led_R.sh >/dev/null 2>&1 &\n" +
                        "}\n" +
                        "start_user_leds\n" +
                        "while true; do\n" +
                        "  CAP=$(cat /sys/class/power_supply/axp2202-battery/capacity 2>/dev/null)\n" +
                        "  [ -z \"$CAP\" ] && CAP=$(cat /sys/class/power_supply/battery/capacity 2>/dev/null)\n" +
                        "  STAT=$(cat /sys/class/power_supply/axp2202-battery/status 2>/dev/null)\n" +

name: Build APK
on: [push]
jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with:
          distribution: 'temurin'
          java-version: '17'
      - name: Build with Gradle
        run: |
          mkdir -p app/src/main/java/com/trimui/led
          cat << 'ENDJAVA' > app/src/main/java/com/trimui/led/MainActivity.java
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
                  String html = "<!DOCTYPE html><html><head><meta charset='utf-8'><style>" +
                      "body{background:#121212;color:#fff;font-family:sans-serif;text-align:center;margin:0;padding:10px;}" +
                      ".row{display:flex;flex-wrap:wrap;justify-content:center;gap:8px;margin-bottom:12px;}" +
                      "button{background:#262626;color:#fff;border:2px solid #444;border-radius:10px;padding:10px 13px;font-size:14px;font-weight:bold;}" +
                      "button.sel{border-color:#00e5ff;background:#163840;}" +
                      "button:focus,button:active{border-color:#fff;}" +
                      ".dot{width:48px;height:48px;border-radius:50%;border:3px solid #fff;padding:0;}" +
                      "</style></head><body>" +
                      "<div class='row'><button id='t0' class='sel' onclick='tgt(0)'>Оба стика</button><button id='t1' onclick='tgt(1)'>Левый стик</button><button id='t2' onclick='tgt(2)'>Правый стик</button></div>" +
                      "<div class='row'><button onclick='m(2)'>Радуга</button><button onclick='m(1)'>Дыхание</button><button onclick='m(3)'>Вращение</button><button onclick='m(4)'>Мигание</button><button style='background:#611;border-color:#f44' onclick='off()'>Выкл</button></div>" +
                      "<div class='row'><button class='dot' style='background:#FF0000' onclick='c(10,0,0)'></button><button class='dot' style='background:#FF6600' onclick='c(10,4,0)'></button><button class='dot' style='background:#FFFF00' onclick='c(10,10,0)'></button><button class='dot' style='background:#00FF00' onclick='c(0,10,0)'></button><button class='dot' style='background:#00FFFF' onclick='c(0,10,10)'></button><button class='dot' style='background:#0000FF' onclick='c(0,0,10)'></button><button class='dot' style='background:#8000FF' onclick='c(6,0,10)'></button><button class='dot' style='background:#FF0080' onclick='c(10,0,5)'></button><button class='dot' style='background:#FFFFFF' onclick='c(10,10,10)'></button></div>" +
                      "<div class='row'><button onclick='b(2)'>25%</button><button onclick='b(5)'>50%</button><button onclick='b(8)'>80%</button><button onclick='b(10)'>100%</button></div>" +
                      "<script>var curT=0,st=[{b:8,m:0,r:6,g:0,bl:10},{b:8,m:0,r:6,g:0,bl:10},{b:8,m:0,r:6,g:0,bl:10}];" +
                      "function tgt(t){curT=t;for(var i=0;i<3;i++)document.getElementById('t'+i).className=(i==t?'sel':'');}" +
                      "function apply(idx){var s=st[idx];Android.setLed(idx,s.b,s.m,s.r,s.g,s.bl);}" +
                      "function upd(fn){if(curT==0){fn(st[1]);fn(st[2]);apply(1);setTimeout(function(){apply(2);},80);}else{fn(st[curT]);apply(curT);}}" +
                      "function m(x){upd(function(s){s.m=x;if(s.b==0)s.b=8;});}" +
                      "function c(r,g,bl){upd(function(s){s.r=r;s.g=g;s.bl=bl;if(s.m==2||s.m==3)s.m=0;if(s.b==0)s.b=8;});}" +
                      "function b(x){upd(function(s){s.b=x;});}" +
                      "function off(){upd(function(s){s.b=0;s.m=0;});}</script></body></html>";
                  wv.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null);
              }
              public static class LedBridge {
                  @JavascriptInterface
                  public synchronized void setLed(int side, int br, int mode, int r, int g, int b) {
                      new Thread(() -> {
                          try {
                              String tag = (side == 1) ? "L" : "R";
                              String range = (side == 1) ? "1 2 3 4 5 6 7 8 9 10 11" : "12 13 14 15 16 17 18 19 20 21 22";
                              String sp = "/data/adb/trimui_led_" + tag + ".sh";
                              int rr = (r * br) / 10, gg = (g * br) / 10, bb = (b * br) / 10;
                              StringBuilder sc = new StringBuilder("#!/system/bin/sh\nset_rgb(){\n  echo $3 > /sys/class/leds/sunxi_led${1}r/brightness 2>/dev/null\n  echo $2 > /sys/class/leds/sunxi_led${1}g/brightness 2>/dev/null\n  echo $4 > /sys/class/leds/sunxi_led${1}b/brightness 2>/dev/null\n}\n");
                              if (br == 0) {
                                  sc.append("for i in ").append(range).append("; do set_rgb $i 0 0 0; done\n");
                              } else if (mode == 0) {
                                  sc.append("for i in ").append(range).append("; do set_rgb $i ").append(rr).append(" ").append(gg).append(" ").append(bb).append("; done\n");
                              } else if (mode == 2) {
                                  sc.append("cols='10:0:0 10:4:0 10:10:0 0:10:0 0:10:10 0:0:10 6:0:10'\nidx=0; for i in ").append(range).append("; do\n  c=$(echo $cols | cut -d' ' -f$(( (idx % 7) + 1 )))\n  set_rgb $i $(( $(echo $c | cut -d: -f1) * ").append(br).append(" / 10 )) $(( $(echo $c | cut -d: -f2) * ").append(br).append(" / 10 )) $(( $(echo $c | cut -d: -f3) * ").append(br).append(" / 10 )); idx=$((idx+1))\ndone\n");
                              } else if (mode == 3) {
                                  sc.append("cols='10:0:0 10:4:0 10:10:0 0:10:0 0:10:10 0:0:10 6:0:10'; off=0\nwhile true; do\n  idx=0; for i in ").append(range).append("; do\n    c=$(echo $cols | cut -d' ' -f$(( ((idx+off) % 7) + 1 )))\n    set_rgb $i $(( $(echo $c | cut -d: -f1) * ").append(br).append(" / 10 )) $(( $(echo $c | cut -d: -f2) * ").append(br).append(" / 10 )) $(( $(echo $c | cut -d: -f3) * ").append(br).append(" / 10 )); idx=$((idx+1))\n  done\n  off=$((off+1)); sleep 0.16\ndone\n");
                              } else if (mode == 1) {
                                  sc.append("while true; do\n  for s in 1 2 4 6 8 10 8 6 4 2 1; do\n    for i in ").append(range).append("; do set_rgb $i $(( ").append(rr).append(" * s / 10 )) $(( ").append(gg).append(" * s / 10 )) $(( ").append(bb).append(" * s / 10 )); done\n    sleep 0.1\n  done\ndone\n");
                              } else if (mode == 4) {
                                  sc.append("while true; do\n  for i in ").append(range).append("; do set_rgb $i ").append(rr).append(" ").append(gg).append(" ").append(bb).append("; done\n  sleep 0.45\n  for i in ").append(range).append("; do set_rgb $i 0 0 0; done\n  sleep 0.45\ndone\n");
                              }
                              String mon = "#!/system/bin/sh\nsleep 6\nCHG=0; LAST=''\nset_all(){ for i in $(seq 1 22); do echo $2 > /sys/class/leds/sunxi_led${i}r/brightness 2>/dev/null; echo $1 > /sys/class/leds/sunxi_led${i}g/brightness 2>/dev/null; echo $3 > /sys/class/leds/sunxi_led${i}b/brightness 2>/dev/null; done; }\nstart_u(){ pkill -9 -f 'trimui_led_L.sh' 2>/dev/null; pkill -9 -f 'trimui_led_R.sh' 2>/dev/null; [ -f /data/adb/trimui_led_L.sh ] && nohup sh /data/adb/trimui_led_L.sh >/dev/null 2>&1 & [ -f /data/adb/trimui_led_R.sh ] && nohup sh /data/adb/trimui_led_R.sh >/dev/null 2>&1 & }\nstart_u\nwhile true; do\n  CAP=$(cat /sys/class/power_supply/axp2202-battery/capacity 2>/dev/null); [ -z \"$CAP\" ] && CAP=$(cat /sys/class/power_supply/battery/capacity 2>/dev/null)\n  STAT=$(cat /sys/class/power_supply/axp2202-battery/status 2>/dev/null); [ -z \"$STAT\" ] && STAT=$(cat /sys/class/power_supply/battery/status 2>/dev/null)\n  if [ \"$STAT\" = 'Charging' ] || [ \"$STAT\" = 'Full' ]; then\n    if [ \"$CHG\" -eq 0 ]; then CHG=1; LAST=''; pkill -9 -f 'trimui_led_L.sh' 2>/dev/null; pkill -9 -f 'trimui_led_R.sh' 2>/dev/null; fi\n    if [ \"$STAT\" = 'Full' ] || [ \"${CAP:-0}\" -ge 100 ]; then\n      LAST='FULL'; set_all 8 8 8; sleep 0.45; set_all 0 0 0; sleep 0.45\n    else\n      C=${CAP:-0}\n      if [ \"$C\" -lt 30 ]; then CUR='RED'; elif [ \"$C\" -lt 50 ]; then CUR='ORG'; elif [ \"$C\" -lt 70 ]; then CUR='CYN'; else CUR='GRN'; fi\n      if [ \"$CUR\" != \"$LAST\" ]; then LAST=\"$CUR\"; case \"$CUR\" in RED) set_all 8 0 0;; ORG) set_all 8 3 0;; CYN) set_all 0 8 8;; GRN) set_all 0 8 0;; esac; fi\n      sleep 3\n    fi\n  else\n    if [ \"$CHG\" -eq 1 ]; then CHG=0; LAST=''; start_u; fi\n    sleep 3\n  fi\ndone\n";
                              String master = "pkill -9 -f '" + sp + "' 2>/dev/null\ncat << 'EOF' > " + sp + "\n" + sc.toString() + "EOF\nchmod 755 " + sp + "\ncat << 'EOF' > /data/adb/service.d/trimui_led_restore.sh\n" + mon + "EOF\nchmod 755 /data/adb/service.d/trimui_led_restore.sh\npkill -9 -f 'trimui_led_restore.sh' 2>/dev/null\nnohup sh /data/adb/service.d/trimui_led_restore.sh >/dev/null 2>&1 &\n";
                              Process p = Runtime.getRuntime().exec("su");
                              DataOutputStream os = new DataOutputStream(p.getOutputStream());
                              os.writeBytes(master + "exit\n");

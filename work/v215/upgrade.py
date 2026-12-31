from pathlib import Path
def change(f,a,b):
 p=Path('../module')/f
 s=p.read_text('utf8');assert a in s,a
 p.write_text(s.replace(a,b,1),'utf8')
a='    move-result-object p1\n    :try_end_0'
p=Path('../module/smali/x.smali')
s=p.read_text('utf8')
i=s.index('    :try_end_0',s.index('.method public final onPackageReady'))
s=s[:i]+'''    iget-object v9, p0, Lx;->b:Ljava/lang/String;
    invoke-static {p0,p1,v9}, Llocal/dnd/Recovery;->init(Ljava/lang/Object;Ljava/lang/ClassLoader;Ljava/lang/String;)V
'''+s[i:]
p.write_text(s,'utf8')
change('apktool.yml','5200819','5200826')
change('apktool.yml','2.0.1-local','2.1.5')
change('res/values/strings.xml','手环勿扰·实测版','手环勿扰·自动恢复')


change('apktool.yml','targetSdkVersion: 35','targetSdkVersion: 34')
change('AndroidManifest.xml','<application ', '<uses-permission android:name="android.permission.ACCESS_NOTIFICATION_POLICY"/><queries><package android:name="com.mi.health"/></queries><application ')
change('AndroidManifest.xml','</application>','<receiver android:name="local.dnd.BandReceiver" android:exported="true"/></application>')

